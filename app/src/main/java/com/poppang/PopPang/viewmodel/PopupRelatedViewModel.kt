package com.poppang.PopPang.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import com.poppang.PopPang.network.PopuprelatedApi
import com.poppang.PopPang.network.RetrofitInstance
import com.poppang.PopPang.network.SelectPopupApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow

class PopupRelatedViewModel(
    private val lists: PopuprelatedApi = RetrofitInstance.popupRelatedApi,
    private val details: SelectPopupApi = RetrofitInstance.selectPopupApi,
) : ViewModel() {
    fun relatedPopups(popupUuid: String) = popupList {
        lists.getPopupRelatedEvent(popupUuid)
    }

    fun nearbyPopups(popupUuid: String) = popupList {
        lists.getNearbyPopups(popupUuid)
    }

    suspend fun getDetail(popupUuid: String) = details.getSelectPopup(popupUuid)

    private fun <T> popupList(request: suspend () -> List<T>) = flow {
        emit(request())
    }.catch { error ->
        if (error is CancellationException || error !is Exception) throw error
        Log.w("PopupRelatedViewModel", "팝업 목록 조회 실패", error)
        emit(emptyList())
    }
}
