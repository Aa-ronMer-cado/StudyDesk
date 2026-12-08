package com.studydesk.android.data.classroom

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import com.studydesk.android.data.local.TallyDatabase
import com.studydesk.android.reminders.Reminders
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal enum class ClassroomIssue { Offline, Consent, Reconnect, Permissions, Access, Setup, Error }

internal data class ClassroomStatus(
    val accountId: String? = null,
    val connected: Boolean = false,
    val authorizing: Boolean = false,
    val syncing: Boolean = false,
    val lastSuccess: Long? = null,
    val issue: ClassroomIssue? = null,
    val trackedCourseIds: Set<String>? = null,
    val courseConfirmationPending: Boolean = false,
    val courseConfirmationRequest: Int = 0,
) {
    val needsCourseConfirmation get() = accountId != null && (courseConfirmationPending || trackedCourseIds == null)

    fun confirmedCoursesForRefresh(reconnecting: Boolean): Set<String>? =
        trackedCourseIds.takeUnless { reconnecting || courseConfirmationPending }
}

internal class ClassroomSync private constructor(private val context: Context) {
    private val prefs = context.getSharedPreferences("classroom_sync", Context.MODE_PRIVATE)
    private val database = TallyDatabase.get(context)
    private val identity = Identity.getAuthorizationClient(context)
    private val mutex = Mutex()
    private val mutableStatus = MutableStateFlow(prefs.getString("account", null).let { account ->
        ClassroomStatus(
            accountId = account,
            connected = prefs.getBoolean("connected", false),
            lastSuccess = prefs.getLong("lastSuccess", 0).takeIf { it > 0 },
            issue = prefs.getString("issue", null)?.let(ClassroomIssue::valueOf),
            trackedCourseIds = account?.let(::savedCourseIds),
            courseConfirmationPending = prefs.getBoolean("courseConfirmationPending", false),
        )
    })
    val status = mutableStatus.asStateFlow()

    private suspend fun requestAccess(interactive: Boolean): AuthorizationResult {
        val request = AuthorizationRequest.builder().setRequestedScopes(scopes)
        if (interactive) request.setPrompt(AuthorizationRequest.Prompt.SELECT_ACCOUNT)
        return withTimeoutOrNull(30_000L) { identity.authorize(request.build()).awaitResult() }
            ?: throw IOException("Google authorization timed out")
    }

    @Synchronized
    fun beginAuthorization(): Boolean {
        if (status.value.authorizing || status.value.syncing) return false
        update { it.copy(authorizing = true) }
        return true
    }

    suspend fun requestInteractiveAccess(): AuthorizationResult {
        if (!hasNetwork()) throw IOException("Classroom is offline")
        return requestAccess(interactive = true)
    }

    fun accessResult(intent: Intent): AuthorizationResult = identity.getAuthorizationResultFromIntent(intent)

    fun cancelAuthorization() = update { it.copy(authorizing = false) }

    fun consentCancelled() = update { it.copy(authorizing = false, issue = ClassroomIssue.Consent) }

    fun authorizationFailed(error: Exception) = update { it.copy(authorizing = false, issue = issueFor(error)) }

    suspend fun connect(result: AuthorizationResult) = mutex.withLock {
        cancelAuthorization()
        performSync(interactive = true) { result }
    }

    suspend fun refresh(): Boolean = mutex.withLock {
        val current = status.value
        if (!current.connected || current.authorizing ||
            current.issue in listOf(ClassroomIssue.Reconnect, ClassroomIssue.Permissions)) return@withLock false
        performSync(interactive = false) { requestAccess(interactive = false) }
    }

    suspend fun disconnect() = mutex.withLock {
        update { it.copy(connected = false, issue = null) }
        workers().cancelUniqueWork(WorkName)
    }

    suspend fun saveTrackedCourses(account: String, courseIds: Set<String>) = mutex.withLock {
        require(status.value.accountId == account)
        update { it.copy(trackedCourseIds = courseIds.toSet(), courseConfirmationPending = false) }
        Reminders.get(context).reconcile()
    }

    private suspend fun performSync(interactive: Boolean, authorize: suspend () -> AuthorizationResult): Boolean {
        if (!hasNetwork()) {
            update { it.copy(issue = ClassroomIssue.Offline) }
            return true
        }
        var token: String? = null
        update { it.copy(syncing = true, issue = null) }
        try {
            val grant = authorize()
            token = grant.accessToken
            if (grant.hasResolution() || token.isNullOrBlank()) {
                needsAuthorization()
                return false
            }
            val api = ClassroomApi(token)
            val account = api.identify()
            val previous = status.value
            if (!interactive && account != previous.accountId) {
                needsAuthorization()
                return false
            }

            val confirmedCourses = previous.confirmedCoursesForRefresh(reconnecting = interactive)
            val courses = database.refreshCourseCatalog(account, api, confirmedCourses.orEmpty())
            if (interactive) {
                update { it.copy(accountId = account, connected = true,
                    lastSuccess = it.lastSuccess.takeIf { previous.accountId == account },
                    trackedCourseIds = savedCourseIds(account), courseConfirmationPending = true,
                    courseConfirmationRequest = it.courseConfirmationRequest + 1) }
                schedule()
            }
            if (confirmedCourses == null) return false

            var failure: Exception? = null
            for (course in courses) {
                try {
                    database.refreshCoursework(course, api)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    if (error is ClassroomHttpError && (error.code == 401 || error.insufficientScope)) throw error
                    if (failure == null || isRetryable(error)) failure = error
                }
            }
            failure?.let { throw it }
            update { it.copy(lastSuccess = System.currentTimeMillis()) }
            return false
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            if (error is ClassroomHttpError && (error.code == 401 || error.insufficientScope)) {
                token?.let {
                    try {
                        withTimeoutOrNull(5_000L) {
                            identity.clearToken(ClearTokenRequest.builder().setToken(it).build()).awaitResult()
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        // A fresh authorization request can still recover the connection.
                    }
                }
                needsAuthorization(if (error.insufficientScope) ClassroomIssue.Permissions else ClassroomIssue.Reconnect)
                return false
            }
            update { it.copy(issue = issueFor(error)) }
            return isRetryable(error)
        } finally {
            update { it.copy(syncing = false) }
            Reminders.get(context).reconcile()
        }
    }

    private fun needsAuthorization(issue: ClassroomIssue = ClassroomIssue.Reconnect) {
        update { it.copy(issue = issue) }
        workers().cancelUniqueWork(WorkName)
    }

    private fun issueFor(error: Exception): ClassroomIssue = when {
        error is ClassroomHttpError && error.code == 403 -> ClassroomIssue.Access
        error is ApiException && error.statusCode == CommonStatusCodes.CANCELED -> ClassroomIssue.Consent
        error is ApiException && error.statusCode == CommonStatusCodes.DEVELOPER_ERROR -> ClassroomIssue.Setup
        !hasNetwork() -> ClassroomIssue.Offline
        else -> ClassroomIssue.Error
    }

    private fun isRetryable(error: Exception): Boolean = when (error) {
        is ClassroomHttpError -> error.code == 408 || error.code == 429 || error.code >= 500
        is ApiException -> error.statusCode == CommonStatusCodes.NETWORK_ERROR || error.statusCode == CommonStatusCodes.TIMEOUT
        else -> error is IOException
    }

    @Synchronized
    private fun update(change: (ClassroomStatus) -> ClassroomStatus) {
        val next = change(mutableStatus.value)
        val editor = prefs.edit().putString("account", next.accountId).putBoolean("connected", next.connected)
            .putLong("lastSuccess", next.lastSuccess ?: 0).putString("issue", next.issue?.name)
            .putBoolean("courseConfirmationPending", next.courseConfirmationPending)
        if (next.accountId != null && next.trackedCourseIds != null) {
            editor.putStringSet("trackedCourses/${next.accountId}", next.trackedCourseIds)
        }
        editor.apply()
        mutableStatus.value = next
    }

    private fun savedCourseIds(account: String) = prefs.getStringSet("trackedCourses/$account", null)?.toSet()

    private fun hasNetwork() = context.getSystemService(ConnectivityManager::class.java).activeNetwork != null

    private fun workers() = WorkManager.getInstance(context)

    private fun schedule() {
        val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val request = PeriodicWorkRequestBuilder<ClassroomWorker>(6, TimeUnit.HOURS)
            .setConstraints(constraints)
            .setInitialDelay(6, TimeUnit.HOURS)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        workers().enqueueUniquePeriodicWork(WorkName, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    companion object {
        private const val WorkName = "classroom-refresh"
        private val scopes = listOf(
            Scope("https://www.googleapis.com/auth/classroom.courses.readonly"),
            Scope("https://www.googleapis.com/auth/classroom.coursework.me.readonly"),
            Scope("openid"),
            Scope("https://www.googleapis.com/auth/userinfo.profile"),
        )
        @Volatile private var instance: ClassroomSync? = null

        fun get(context: Context): ClassroomSync = instance ?: synchronized(this) {
            instance ?: ClassroomSync(context.applicationContext).also { instance = it }
        }
    }
}

class ClassroomWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result =
        if (ClassroomSync.get(applicationContext).refresh()) Result.retry() else Result.success()
}

private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { continuation ->
    addOnCompleteListener { task ->
        when {
            task.isCanceled -> continuation.cancel()
            task.isSuccessful -> continuation.resume(task.result)
            else -> continuation.resumeWithException(task.exception ?: IOException())
        }
    }
}
