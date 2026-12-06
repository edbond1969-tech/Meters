package com.example.meters.ui.navigation

object Routes {
    const val PLACES = "place_list"
    const val SUMMARY = "summary"
    const val REPORTS = "reports_archive"
    const val SETTINGS = "settings"
    const val EXPORT_PDF = "export_pdf"

    const val ADD_PLACE_PATTERN = "add_place?placeId={placeId}"
    const val PLACE_DETAIL_PATTERN = "place_detail/{placeId}"
    const val ADD_COUNTER_PATTERN = "add_counter?placeId={placeId}"
    const val COUNTER_DETAIL_PATTERN = "counter_detail/{counterId}"

    fun addPlace(placeId: Int = 0) = "add_place?placeId=$placeId"
    fun placeDetail(placeId: Int) = "place_detail/$placeId"
    fun addCounter(placeId: Int = 0) = "add_counter?placeId=$placeId"
    fun counterDetail(counterId: Int) = "counter_detail/$counterId"
}