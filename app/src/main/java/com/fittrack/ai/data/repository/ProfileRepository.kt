package com.fittrack.ai.data.repository

import com.fittrack.ai.data.local.dao.UserProfileDao
import com.fittrack.ai.data.local.entities.UserProfileEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class ProfileRepository(private val userProfileDao: UserProfileDao) {
    suspend fun getProfile(): UserProfileEntity? = withContext(Dispatchers.IO) {
        userProfileDao.getProfile()
    }

    fun getProfileFlow(): Flow<UserProfileEntity?> {
        return userProfileDao.getProfileFlow()
    }

    suspend fun insertProfile(profile: UserProfileEntity) = withContext(Dispatchers.IO) {
        userProfileDao.insert(profile)
    }

    suspend fun deleteAll() = withContext(Dispatchers.IO) {
        userProfileDao.deleteAll()
    }
}
