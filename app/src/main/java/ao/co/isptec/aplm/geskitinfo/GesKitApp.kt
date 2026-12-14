package ao.co.isptec.aplm.geskitinfo

import android.app.Application
import ao.co.isptec.aplm.geskitinfo.data.repository.ServiceLocator

class GesKitApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ServiceLocator.init(this)
    }
}