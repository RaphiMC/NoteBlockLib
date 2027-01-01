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

import net.raphimc.noteblocklib.model.note.Note;
import net.raphimc.noteblocklib.model.song.Song;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public final class SongResampler {

    private SongResampler() {
    }

    /**
     * Converts a song with dynamic tempo changes into one with a static tempo. This allows the song to be played in players which don't support dynamic tempo changes.
     *
     * @param song The song
     */
    public static void precomputeTempoEvents(final Song song) {
        if (song.getTempoEvents().getTicks().size() > 1) {
            changeTickSpeed(song, song.getTempoEvents().getTempoRange()[1]);
        }
    }

    /**
     * Changes the tick speed (sample rate) of a song, without changing the musical speed or length.<br>
     * Changing the speed to a lower one than original will result in a loss of timing precision.
     *
     * @param song     The song
     * @param newTempo The new tick speed (Ticks per second)
     */
    public static void changeTickSpeed(final Song song, final float newTempo) {
        final Map<Double, List<Note>> notesByTime = getNotesByTime(song);
        song.getNotes().clear();
        for (Map.Entry<Double, List<Note>> entry : notesByTime.entrySet()) {
            song.getNotes().add(Math.toIntExact(Math.round(entry.getKey() / 1000D * newTempo)), entry.getValue());
        }
        song.getTempoEvents().clear();
        song.getTempoEvents().set(0, newTempo);
    }

    /**
     * Gets a map of notes grouped by their time in milliseconds, taking into account tempo changes.
     *
     * @param song The song
     * @return A map of notes grouped by their time in milliseconds
     */
    public static Map<Double, List<Note>> getNotesByTime(final Song song) {
        final Map<Double, List<Note>> notesByTime = new HashMap<>(song.getNotes().getTicks().size());
        final Set<Integer> ticks = new TreeSet<>(song.getNotes().getTicks());
        ticks.addAll(song.getTempoEvents().getTicks());

        int lastTick = 0;
        double totalMilliseconds = 0D;
        for (int tick : ticks) {
            final float tps = song.getTempoEvents().getEffectiveTempo(lastTick);
            final int ticksInSegment = tick - lastTick;
            final double segmentMilliseconds = (ticksInSegment / tps) * 1000D;
            totalMilliseconds += segmentMilliseconds;
            lastTick = tick;

            final List<Note> notes = song.getNotes().get(tick);
            if (notes != null) {
                notesByTime.computeIfAbsent(totalMilliseconds, k -> new ArrayList<>()).addAll(notes);
            }
        }
        return notesByTime;
    }

}
