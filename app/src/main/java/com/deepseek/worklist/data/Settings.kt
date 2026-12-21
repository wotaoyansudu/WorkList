package com.deepseek.worklist.data

import android.content.Context

/**
 * 两三个开关，不值得为它引入 DataStore，SharedPreferences 足够。
 */
class Settings(context: Context) {

    private val prefs = context.getSharedPreferences("worklist", Context.MODE_PRIVATE)

    /** 是否把"已完成"的行先收起来。默认不收，看到全貌更安心。 */
    var hideDone: Boolean
        get() = prefs.getBoolean(KEY_HIDE_DONE, false)
        set(value) = prefs.edit().putBoolean(KEY_HIDE_DONE, value).apply()

    /**
     * 打开 App 时先进哪个界面：0 = 工作，1 = 生活。
     *
     * 存 -1 表示"没设过默认"，这时按工作界面开场；界面右上那枚小圆点
     * 只有在"当前界面正是默认界面"时才是实心的，所以没设过时要显示成空心。
     */
    var defaultSpace: Int
        get() = prefs.getInt(KEY_DEFAULT_SPACE, NO_DEFAULT)
        set(value) = prefs.edit().putInt(KEY_DEFAULT_SPACE, value).apply()

    /** 实际开场用的界面：没设过默认（或非法脏值）就进工作。 */
    val startSpace: Int
        get() = if (defaultSpace == SPACE_LIFE) SPACE_LIFE else SPACE_WORK

    companion object {
        const val SPACE_WORK = 0
        const val SPACE_LIFE = 1
        const val NO_DEFAULT = -1

        private const val KEY_HIDE_DONE = "hide_done"
        private const val KEY_DEFAULT_SPACE = "default_space"
    }
}
