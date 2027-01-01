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

import net.raphimc.noteblocklib.format.minecraft.MinecraftInstrument;
import net.raphimc.noteblocklib.format.nbs.model.NbsCustomInstrument;
import net.raphimc.noteblocklib.model.note.Instrument;
import net.raphimc.noteblocklib.model.note.Note;
import net.raphimc.noteblocklib.model.song.Song;

import java.util.Collections;
import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.Set;

public final class SongUtil {

    private SongUtil() {
    }

    /**
     * @param song The song
     * @return True if the song contains notes which are outside the vanilla Minecraft octave range.
     */
    public static boolean hasOutsideMinecraftOctaveRangeNotes(final Song song) {
        return song.getNotes().testEach(Note::isOutsideMinecraftOctaveRange);
    }

    /**
     * Returns a list of all used instruments in a song.
     *
     * @param song The song
     * @return The used instruments
     */
    public static Set<Instrument> getUsedInstruments(final Song song) {
        final Set<Instrument> usedInstruments = Collections.newSetFromMap(new IdentityHashMap<>());
        song.getNotes().forEach(note -> usedInstruments.add(note.getInstrument()));
        return usedInstruments;
    }

    /**
     * Returns a list of all used vanilla instruments in a song.
     *
     * @param song The song
     * @return The used instruments
     */
    public static Set<MinecraftInstrument> getUsedVanillaInstruments(final Song song) {
        final Set<MinecraftInstrument> usedInstruments = EnumSet.noneOf(MinecraftInstrument.class);
        song.getNotes().forEach(note -> {
            if (note.getInstrument() instanceof MinecraftInstrument) {
                usedInstruments.add((MinecraftInstrument) note.getInstrument());
            }
        });
        return usedInstruments;
    }

    /**
     * Returns a list of all used NBS custom instruments in a song.
     *
     * @param song The song
     * @return The used custom instruments
     */
    public static Set<NbsCustomInstrument> getUsedNbsCustomInstruments(final Song song) {
        final Set<NbsCustomInstrument> usedInstruments = Collections.newSetFromMap(new IdentityHashMap<>());
        song.getNotes().forEach(note -> {
            if (note.getInstrument() instanceof NbsCustomInstrument) {
                usedInstruments.add((NbsCustomInstrument) note.getInstrument());
            }
        });
        return usedInstruments;
    }

}
