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
package net.raphimc.noteblocklib.format.minecraft;

import net.raphimc.noteblocklib.model.note.Instrument;

import java.util.Objects;

public class ShiftedMinecraftInstrument implements Instrument {

    private final MinecraftInstrument instrument;
    private final int octavesShift;

    public ShiftedMinecraftInstrument(final MinecraftInstrument instrument, final int octavesShift) {
        if (instrument == null) {
            throw new IllegalArgumentException("Instrument must be non-null");
        }
        this.instrument = instrument;
        this.octavesShift = octavesShift;
    }

    public String mcSoundName() {
        if (this.octavesShift == 0) {
            return this.instrument.mcSoundName();
        } else {
            return this.instrument.mcSoundName() + '_' + this.octavesShift;
        }
    }

    public MinecraftInstrument getInstrument() {
        return this.instrument;
    }

    public int getOctavesShift() {
        return this.octavesShift;
    }

    @Override
    public ShiftedMinecraftInstrument copy() {
        return this;
    }

    @Override
    public boolean equals(final Object o) {
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        final ShiftedMinecraftInstrument that = (ShiftedMinecraftInstrument) o;
        return this.octavesShift == that.octavesShift && this.instrument == that.instrument;
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.instrument, this.octavesShift);
    }

}
