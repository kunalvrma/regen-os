package com.kunalv.regenos.lifelog.ui.timemachine

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.kunalv.regenos.lifelog.data.local.AppDatabase
import com.kunalv.regenos.lifelog.data.local.LifelogDay
import kotlinx.coroutines.flow.Flow

class TimeMachineViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AppDatabase.getDatabase(application).lifelogDao()

    val pagedDays: Flow<PagingData<LifelogDay>> = Pager(
        config = PagingConfig(pageSize = 20, enablePlaceholders = false),
        pagingSourceFactory = { dao.getCompletedDaysPaged() }
    ).flow
}
