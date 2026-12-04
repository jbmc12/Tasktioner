package com.tasktioner.app.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.tasktioner.app.R

/**
 * A picture the user can pick. The backend stores only [key] ("study", "fox"...), so the same key shows
 * the matching picture in both the web and the mobile app.
 *
 * @property key the value saved in the database
 * @property drawable the picture in res/drawable
 * @property label the name read by TalkBack and shown in pickers
 */
data class PictureOption(val key: String, @DrawableRes val drawable: Int, @StringRes val label: Int)

/** Pictures for categories. Same keys and order as the web app's catalog.ts. */
val CategoryImages = listOf(
    PictureOption("study", R.drawable.category_study, R.string.image_study),
    PictureOption("home", R.drawable.category_home, R.string.image_home),
    PictureOption("work", R.drawable.category_work, R.string.image_work),
    PictureOption("health", R.drawable.category_health, R.string.image_health),
    PictureOption("shopping", R.drawable.category_shopping, R.string.image_shopping),
    PictureOption("travel", R.drawable.category_travel, R.string.image_travel),
    PictureOption("money", R.drawable.category_money, R.string.image_money),
    PictureOption("other", R.drawable.category_other, R.string.image_other),
)

/** Profile avatars. Same keys and order as the web app's catalog.ts. */
val Avatars = listOf(
    PictureOption("fox", R.drawable.avatar_fox, R.string.avatar_fox),
    PictureOption("owl", R.drawable.avatar_owl, R.string.avatar_owl),
    PictureOption("cat", R.drawable.avatar_cat, R.string.avatar_cat),
    PictureOption("frog", R.drawable.avatar_frog, R.string.avatar_frog),
    PictureOption("panda", R.drawable.avatar_panda, R.string.avatar_panda),
    PictureOption("robot", R.drawable.avatar_robot, R.string.avatar_robot),
)

/** @return the drawable for a category key; unknown keys fall back to "other" instead of crashing */
@DrawableRes
fun categoryImage(key: String?): Int =
    CategoryImages.firstOrNull { it.key == key }?.drawable ?: R.drawable.category_other

/** @return the drawable for an avatar key; unknown keys fall back to the fox */
@DrawableRes
fun avatarImage(key: String?): Int =
    Avatars.firstOrNull { it.key == key }?.drawable ?: R.drawable.avatar_fox
