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

import net.raphimc.noteblocklib.format.txt.model.TxtNote;
import net.raphimc.noteblocklib.format.txt.model.TxtSong;

import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class TxtIo {

    private TxtIo() {
    }

    public static TxtSong readSong(final InputStream is, final String fileName) throws IOException {
        final BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
        final TxtSong song = new TxtSong(fileName);

        final Map<Integer, List<TxtNote>> notes = song.getTxtNotes();
        while (true) {
            final String line = reader.readLine();
            if (line == null) {
                break;
            }
            if (line.isEmpty()) {
                continue;
            }

            if (line.startsWith("// Name: ")) {
                song.setTitle(line.substring(9));
            } else if (line.startsWith("// Author: ")) {
                song.setAuthor(line.substring(11));
            } else {
                try {
                    final String[] split = line.split(":");
                    final TxtNote note = new TxtNote();
                    note.setInstrument(Integer.parseInt(split[2]));
                    note.setKey(Integer.parseInt(split[1]));
                    notes.computeIfAbsent(Integer.parseInt(split[0]), k -> new ArrayList<>()).add(note);
                } catch (NumberFormatException | IndexOutOfBoundsException ignored) {
                }
            }
        }

        TxtConverter.fillGeneralData(song);
        return song;
    }

    public static void writeSong(final TxtSong song, final OutputStream os) throws IOException {
        final OutputStreamWriter writer = new OutputStreamWriter(new BufferedOutputStream(os), StandardCharsets.UTF_8);
        if (song.getTitle() != null) {
            writer.write("// Name: " + song.getTitle() + "\n");
        }
        if (song.getAuthor() != null) {
            writer.write("// Author: " + song.getAuthor() + "\n");
        }

        for (Map.Entry<Integer, List<TxtNote>> entry : song.getTxtNotes().entrySet()) {
            for (TxtNote txtNote : entry.getValue()) {
                writer.write(entry.getKey() + ":" + txtNote.getKey() + ":" + txtNote.getInstrument() + "\n");
            }
        }

        writer.flush();
    }

}
