package com.aefyr.sai.installer2.base.model

import android.content.Context
import android.util.Log
import com.aefyr.sai.model.common.PackageMeta
import com.aefyr.sai.utils.Stopwatch

class SaiPiSessionState private constructor(
    private val mSessionId: String,
    private val mStatus: SaiPiSessionStatus
) : Comparable<SaiPiSessionState> {

    private var mPackageName: String? = null
    private var mAppTempName: String? = null
    private var mPackageMeta: PackageMeta? = null
    private var mLastUpdate: Long = System.currentTimeMillis()
    private var mShortError: String? = null
    private var mFullError: String? = null

    fun sessionId(): String {
        return mSessionId
    }

    fun status(): SaiPiSessionStatus {
        return mStatus
    }

    fun packageName(): String? {
        return mPackageName
    }

    fun appTempName(): String? {
        if (mAppTempName != null)
            return mAppTempName

        if (mPackageName != null)
            return mPackageName

        return null
    }

    fun packageMeta(): PackageMeta? {
        return mPackageMeta
    }

    /**
     * @return user-readable error description
     */
    fun shortError(): String? {
        return mShortError
    }

    /**
     * @return full error info for debugging and stuff. May be same as [shortError] if there's no better info
     */
    fun fullError(): String? {
        return mFullError
    }

    fun lastUpdate(): Long {
        return mLastUpdate
    }

    override fun hashCode(): Int {
        return sessionId().hashCode()
    }

    override fun equals(other: Any?): Boolean {
        return other is SaiPiSessionState && other.sessionId() == sessionId()
    }

    override fun toString(): String {
        val sb = StringBuilder()
        sb.append(String.format("SaiPiSessionState: sessionId=%s, status=%s", sessionId(), status()))
        return sb.toString()
    }

    override fun compareTo(other: SaiPiSessionState): Int {
        return other.lastUpdate().compareTo(lastUpdate())
    }

    class Builder(sessionId: String, status: SaiPiSessionStatus) {
        private val mState: SaiPiSessionState = SaiPiSessionState(sessionId, status)

        fun packageName(packageName: String?): Builder {
            mState.mPackageName = packageName
            return this
        }

        fun appTempName(tempAppName: String?): Builder {
            mState.mAppTempName = tempAppName
            return this
        }

        fun resolvePackageMeta(c: Context): Builder {
            val packageName = mState.mPackageName ?: return this

            val sw = Stopwatch()
            mState.mPackageMeta = PackageMeta.forPackage(c, packageName)
            Log.d("SaiPiSessionState", String.format("Got PackageMeta in %d ms.", sw.millisSinceStart()))
            return this
        }

        fun packageMeta(packageMeta: PackageMeta?): Builder {
            mState.mPackageMeta = packageMeta
            return this
        }

        fun error(shortError: String?, fullError: String?): Builder {
            mState.mShortError = shortError
            mState.mFullError = fullError ?: shortError
            return this
        }

        fun build(): SaiPiSessionState {
            mState.mLastUpdate = System.currentTimeMillis()
            return mState
        }
    }
}
