package com.rootexplorer

import android.app.Application
import com.topjohnwu.superuser.Shell

class RootExplorerApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Shell.setDefaultBuilder(
            Shell.Builder.create()
                .setFlags(Shell.FLAG_MOUNT_MASTER)
                .setTimeout(10)
        )
    }
}