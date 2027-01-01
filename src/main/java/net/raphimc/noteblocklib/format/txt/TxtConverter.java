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
package net.raphimc.noteblocklib.format.txt;

import net.raphimc.noteblocklib.format.minecraft.MinecraftInstrument;
import net.raphimc.noteblocklib.format.txt.model.TxtNote;
import net.raphimc.noteblocklib.format.txt.model.TxtSong;
import net.raphimc.noteblocklib.model.note.Note;
import net.raphimc.noteblocklib.model.song.Song;
import net.raphimc.noteblocklib.util.SongResampler;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class TxtConverter {

    private TxtConverter() {
    }

    /**
     * Fills the general data of the given song from the TXT specific data.
     *
     * @param song The song
     */
    public static void fillGeneralData(final TxtSong song) {
        song.getTempoEvents().set(0, TxtDefinitions.TEMPO);
        for (Map.Entry<Integer, List<TxtNote>> entry : song.getTxtNotes().entrySet()) {
            for (TxtNote txtNote : entry.getValue()) {
                final Note note = new Note();
                note.setInstrument(MinecraftInstrument.fromMcId(txtNote.getInstrument()));
                note.setMcKey(txtNote.getKey());
                song.getNotes().add(entry.getKey(), note);
            }
        }
    }

    /**
     * Creates a new TXT song from the general data of the given song (Also copies some format specific fields if applicable).
     *
     * @param song The song
     * @return The new TXT song
     */
    public static TxtSong createSong(Song song) {
        song = song.copy();
        SongResampler.changeTickSpeed(song, TxtDefinitions.TEMPO);

        final TxtSong newSong = new TxtSong();
        newSong.copyGeneralData(song);

        for (int tick : song.getNotes().getTicks()) {
            for (Note note : song.getNotes().get(tick)) {
                if (note.getInstrument() instanceof MinecraftInstrument && note.getVolume() > 0) {
                    final TxtNote txtNote = new TxtNote();
                    txtNote.setInstrument(((MinecraftInstrument) note.getInstrument()).mcId());
                    txtNote.setKey(note.getMcKey());
                    newSong.getTxtNotes().computeIfAbsent(tick, k -> new ArrayList<>()).add(txtNote);
                }
            }
        }

        return newSong;
    }

}
