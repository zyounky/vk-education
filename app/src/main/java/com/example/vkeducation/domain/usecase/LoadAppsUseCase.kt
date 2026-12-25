package com.example.vkeducation.domain.usecase

import com.example.vkeducation.domain.model.AppInfo
import com.example.vkeducation.domain.repository.AppsRepository
import javax.inject.Inject

class LoadAppsUseCase @Inject constructor(private val repository: AppsRepository) {
    suspend operator fun invoke(): List<AppInfo> = repository.loadApps()
}
