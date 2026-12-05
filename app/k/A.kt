package x

import android.app.Application

class A : Application() {
    override fun onCreate() {
        super.onCreate()
        L.load(this)
    }
}
