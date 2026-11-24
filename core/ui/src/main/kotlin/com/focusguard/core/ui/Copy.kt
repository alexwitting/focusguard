package com.focusguard.core.ui

/** Text shown by the shared components: the PIN pad and the time and day pickers. */
object Copy {
    const val CANCEL = "Cancel"
    const val OK = "OK"

    object Pin {
        const val DELETE = "Delete"
        const val INCORRECT = "Incorrect PIN"
        const val ONE_TRY_LEFT = "Incorrect PIN · 1 try left"

        fun triesLeft(tries: Int) = "Incorrect PIN · $tries tries left"

        fun lockedOut(wait: String) = "Too many tries. Try again in $wait"

        fun digitsEntered(
            filled: Int,
            total: Int,
        ) = "$filled of $total digits entered"
    }

    object Days {
        const val EVERY_DAY = "Every day"
        const val WEEKDAYS = "Weekdays"
        const val WEEKENDS = "Weekends"
    }

    fun change(label: String) = "Change $label"
}
