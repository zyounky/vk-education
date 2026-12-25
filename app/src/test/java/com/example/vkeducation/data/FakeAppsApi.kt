package com.example.vkeducation.data

internal class FakeAppsApi(
    var catalogResponse: suspend () -> List<AppDto> = { error("Unexpected catalog request") },
    var detailsResponse: suspend (String) -> AppDetailsDto = { error("Unexpected details request") }
) : AppsApi {
    var catalogRequests = 0
        private set
    val detailsRequests = mutableListOf<String>()

    override suspend fun getCatalog(): List<AppDto> {
        catalogRequests++
        return catalogResponse()
    }

    override suspend fun getAppDetails(id: String): AppDetailsDto {
        detailsRequests += id
        return detailsResponse(id)
    }
}
