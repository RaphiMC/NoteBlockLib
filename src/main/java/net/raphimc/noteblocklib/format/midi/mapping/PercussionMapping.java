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
package net.raphimc.noteblocklib.format.midi.mapping;

import net.raphimc.noteblocklib.format.minecraft.MinecraftInstrument;

public class PercussionMapping {

    private final MinecraftInstrument instrument;
    private final int nbsKey;

    public PercussionMapping(final MinecraftInstrument instrument, final int nbsKey) {
        this.instrument = instrument;
        this.nbsKey = nbsKey;
    }

    public MinecraftInstrument getInstrument() {
        return this.instrument;
    }

    public int getNbsKey() {
        return this.nbsKey;
    }

}
