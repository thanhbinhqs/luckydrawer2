package vn.name.binh.luckydrawer

import android.app.Application
import vn.name.binh.luckydrawer.data.AppDatabase

class LuckyDrawerApplication : Application() {
    val database by lazy { AppDatabase.getDatabase(this) }
}
