/*
 * This file is part of NoteBlockLib - https://github.com/RaphiMC/NoteBlockLib
 * Copyright (C) 2022-2027 RK_01/RaphiMC and contributors
 *
 * SPDX-License-Identifier: LGPL-3.0-or-later
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package net.raphimc.noteblocklib.util;

import java.util.Locale;

public final class TimerHack {

    /**
     * Set this to false (Before using the NoteBlockLib API) to disable the timer hack (Useful if you have your own way of enabling high resolution timers)
     */
    @SuppressWarnings("checkstyle:VisibilityModifier")
    public static boolean ENABLED = System.getProperty("os.name").toLowerCase(Locale.ROOT).startsWith("windows");
    private static Thread THREAD;

    private TimerHack() {
    }

    /**
     * Starts a thread which indefinitely sleeps to force the JVM to enable high resolution timers on Windows.
     */
    public static synchronized void ensureRunning() {
        if (ENABLED && THREAD == null) {
            THREAD = new Thread(() -> {
                while (true) {
                    try {
                        Thread.sleep(Long.MAX_VALUE);
                    } catch (final InterruptedException ignored) {
                    }
                }
            }, "NoteBlockLib-TimerHack");
            THREAD.setDaemon(true);
            THREAD.start();
        }
    }

}
