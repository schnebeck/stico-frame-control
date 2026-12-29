# SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
# SPDX-License-Identifier: GPL-3.0-or-later
# Producer: thorsten.schnebeck@gmx.net
# Generator: Claude Opus 5.6

# Merging classes gives their fields a common type and adds casts to the real one. In media3 such a cast
# can name a platform class of a later Android version, and the app then stops on an earlier one.
-keep,allowshrinking,allowobfuscation class androidx.media3.** { *; }
