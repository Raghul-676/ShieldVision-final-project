package com.shieldvision.pro.ui

object Routes {
    const val LOGIN          = "login"
    const val SERVER_SETUP   = "server_setup"

    // Admin
    const val ADMIN_DASHBOARD = "admin/dashboard"
    const val ADMIN_CAMERAS   = "admin/cameras"
    const val ADMIN_USERS     = "admin/users"
    const val ADMIN_ALERTS    = "admin/alerts"
    const val CAMERA_DETAIL   = "admin/camera/{cameraId}"

    // User
    const val USER_DASHBOARD  = "user/dashboard"
    const val CAMERA_VIEW     = "user/camera/{cameraId}"

    fun cameraDetail(id: Int) = "admin/camera/$id"
    fun cameraView(id: Int)   = "user/camera/$id"
}
