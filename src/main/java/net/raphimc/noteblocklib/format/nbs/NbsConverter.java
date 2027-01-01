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
package net.raphimc.noteblocklib.format.nbs;

import net.raphimc.noteblocklib.format.mcsp2.model.McSp2Song;
import net.raphimc.noteblocklib.format.midi.MidiDefinitions;
import net.raphimc.noteblocklib.format.minecraft.MinecraftInstrument;
import net.raphimc.noteblocklib.format.nbs.model.NbsCustomInstrument;
import net.raphimc.noteblocklib.format.nbs.model.NbsLayer;
import net.raphimc.noteblocklib.format.nbs.model.NbsNote;
import net.raphimc.noteblocklib.format.nbs.model.NbsSong;
import net.raphimc.noteblocklib.format.nbs.model.event.NbsShowSavePopupEvent;
import net.raphimc.noteblocklib.format.nbs.model.event.NbsSoundStopperEvent;
import net.raphimc.noteblocklib.format.nbs.model.event.NbsToggleBackgroundAccentEvent;
import net.raphimc.noteblocklib.format.nbs.model.event.NbsToggleRainbowEvent;
import net.raphimc.noteblocklib.model.event.Event;
import net.raphimc.noteblocklib.model.note.Note;
import net.raphimc.noteblocklib.model.song.Song;
import net.raphimc.noteblocklib.util.MathUtil;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import static net.raphimc.noteblocklib.format.nbs.NbsDefinitions.*;

public final class NbsConverter {

    private NbsConverter() {
    }

    /**
     * Fills the general data of the given song from the NBS specific data.
     *
     * @param song The song
     */
    public static void fillGeneralData(final NbsSong song) {
        song.getTempoEvents().set(0, song.getTempo() / 100F);
        final Map<NbsCustomInstrument, NbsCustomInstrument> customInstrumentMap = new IdentityHashMap<>(song.getCustomInstruments().size()); // Cache map to avoid creating new instances for each note
        for (NbsCustomInstrument customInstrument : song.getCustomInstruments()) {
            customInstrumentMap.put(customInstrument, customInstrument.copy().setPitch(F_SHARP_4_KEY));
        }

        final Map<Integer, NbsLayer> layers = song.getLayers();
        final boolean hasSoloLayers = layers.values().stream().anyMatch(layer -> layer.getStatus() == NbsLayer.Status.SOLO);
        for (Map.Entry<Integer, NbsLayer> entry : layers.entrySet()) {
            final NbsLayer layer = entry.getValue();
            for (Map.Entry<Integer, NbsNote> noteEntry : layer.getNotes().entrySet()) {
                final NbsNote nbsNote = noteEntry.getValue();

                final Note note = new Note();
                note.setGroupId(entry.getKey());
                final float effectiveKey = (float) (MathUtil.clamp(nbsNote.getKey(), LOWEST_KEY, HIGHEST_KEY) * PITCHES_PER_KEY + nbsNote.getPitch()) / PITCHES_PER_KEY;
                note.setMidiKey(MathUtil.clamp(LOWEST_MIDI_KEY + effectiveKey, MidiDefinitions.LOWEST_KEY, MidiDefinitions.HIGHEST_KEY));

                if (nbsNote.getInstrument() < song.getVanillaInstrumentCount()) {
                    note.setInstrument(MinecraftInstrument.fromNbsId(nbsNote.getInstrument()));
                } else {
                    final NbsCustomInstrument nbsCustomInstrument = song.getCustomInstruments().get(nbsNote.getInstrument() - song.getVanillaInstrumentCount());
                    if (song.getVersion() >= 4) {
                        if (TEMPO_CHANGER_CUSTOM_INSTRUMENT_NAME.equals(nbsCustomInstrument.getName())) {
                            song.getTempoEvents().set(noteEntry.getKey(), Math.abs(nbsNote.getPitch() / 15F));
                            continue;
                        }
                        if (TOGGLE_RAINBOW_CUSTOM_INSTRUMENT_NAME.equals(nbsCustomInstrument.getName())) {
                            song.getEvents().add(noteEntry.getKey(), NbsToggleRainbowEvent.INSTANCE);
                            continue;
                        }
                    }
                    if (song.getVersion() >= 5) {
                        if (SOUND_STOPPER_CUSTOM_INSTRUMENT_NAME.equals(nbsCustomInstrument.getName())) {
                            final short startLayer = (short) Math.max(nbsNote.getPitch(), 0);
                            final short endLayer = (short) Math.max((short) (((nbsNote.getPanning() + 156) % 256) + ((nbsNote.getVelocity() + 156) % 256) * 256), startLayer);
                            song.getEvents().add(noteEntry.getKey(), new NbsSoundStopperEvent(startLayer, endLayer));
                            continue;
                        }
                        if (SHOW_SAVE_POPUP_CUSTOM_INSTRUMENT_NAME.equals(nbsCustomInstrument.getName())) {
                            song.getEvents().add(noteEntry.getKey(), NbsShowSavePopupEvent.INSTANCE);
                            continue;
                        }
                        if (nbsCustomInstrument.getNameOr("").toLowerCase(Locale.ROOT).contains(CHANGE_COLOR_CUSTOM_INSTRUMENT_NAME.toLowerCase(Locale.ROOT))) {
                            continue;
                        }
                        if (TOGGLE_BACKGROUND_ACCENT_CUSTOM_INSTRUMENT_NAME.equals(nbsCustomInstrument.getName())) {
                            song.getEvents().add(noteEntry.getKey(), NbsToggleBackgroundAccentEvent.INSTANCE);
                            continue;
                        }
                    }

                    final int pitchModifier = nbsCustomInstrument.getPitch() - F_SHARP_4_KEY;
                    if (pitchModifier != 0) { // Pre-apply pitch modifier to note to make it easier for player implementations
                        note.setMidiKey(MathUtil.clamp(note.getMidiKey() + pitchModifier, MidiDefinitions.LOWEST_KEY, MidiDefinitions.HIGHEST_KEY));
                        note.setInstrument(customInstrumentMap.get(nbsCustomInstrument)); // Use custom instrument with no pitch modifier, because the pitch modifier is already applied to the note
                    } else {
                        note.setInstrument(nbsCustomInstrument);
                    }
                }

                note.setVolume(MathUtil.clamp(Math.min(layer.getVolume() / 100F, 1F) * (nbsNote.getVelocity() / 100F), 0F, 1F));
                if (layer.getPanning() == CENTER_PANNING) { // Special case
                    note.setPanning(MathUtil.clamp((nbsNote.getPanning() - CENTER_PANNING) / 100F, -1F, 1F));
                } else {
                    note.setPanning(MathUtil.clamp(((layer.getPanning() - CENTER_PANNING) + (nbsNote.getPanning() - CENTER_PANNING)) / 200F, -1F, 1F));
                }

                if (layer.getStatus() == NbsLayer.Status.LOCKED) { // Locked layers are muted
                    note.setVolume(0F);
                } else if (hasSoloLayers && layer.getStatus() != NbsLayer.Status.SOLO) { // Non-solo layers are muted if there are solo layers
                    note.setVolume(0F);
                }

                song.getNotes().add(noteEntry.getKey(), note);
            }
        }
    }

    /**
     * Creates a new NBS song from the general data of the given song (Also copies some format specific fields if applicable).
     *
     * @param song The song
     * @return The new NBS song
     */
    public static NbsSong createSong(final Song song) {
        final NbsSong newSong = new NbsSong();
        newSong.copyGeneralData(song);
        newSong.setLength((short) song.getNotes().getLengthInTicks());
        newSong.setTempo((short) Math.round(song.getTempoEvents().get(0) * 100F));

        final int maxNotesPerGroup = song.getNotes().getTicks().stream()
            .map(tick -> song.getNotes().get(tick))
            .mapToInt(notes -> notes.stream()
                .collect(Collectors.groupingBy(Note::getGroupId, Collectors.counting())).values().stream()
                .mapToInt(Long::intValue)
                .max().orElse(0))
            .max().orElse(0);

        for (int tick : song.getNotes().getTicks()) {
            final List<Note> notes = song.getNotes().get(tick);
            for (int i = 0; i < notes.size(); i++) {
                final Note note = notes.get(i);
                final NbsNote nbsNote = new NbsNote();
                if (note.getInstrument() instanceof MinecraftInstrument) {
                    nbsNote.setInstrument(((MinecraftInstrument) note.getInstrument()).nbsId());
                } else if (note.getInstrument() instanceof NbsCustomInstrument) {
                    final NbsCustomInstrument customInstrument = (NbsCustomInstrument) note.getInstrument();
                    if (!newSong.getCustomInstruments().contains(customInstrument)) {
                        newSong.getCustomInstruments().add(customInstrument);
                    }
                    nbsNote.setInstrument(newSong.getVanillaInstrumentCount() + newSong.getCustomInstruments().indexOf(customInstrument));
                } else {
                    continue;
                }

                // NBS limits the key range, but the pitch can be adjusted to reach the desired key anyway
                nbsNote.setKey(MathUtil.clamp(note.getNbsKey(), NbsDefinitions.LOWEST_KEY, NbsDefinitions.HIGHEST_KEY));
                final int keyDiff = nbsNote.getKey() - note.getNbsKey();
                nbsNote.setPitch((short) Math.round((note.getFractionalKeyPart() - keyDiff) * NbsDefinitions.PITCHES_PER_KEY));
                nbsNote.setVelocity(Math.round(note.getVolume() * 100F));
                nbsNote.setPanning(Math.round(note.getPanning() * 100F) + NbsDefinitions.CENTER_PANNING);

                NbsLayer nbsLayer;
                if (note.getGroupId() < 0) { // Ungrouped notes
                    nbsLayer = newSong.getLayers().computeIfAbsent(i, k -> new NbsLayer());
                } else {
                    if (maxNotesPerGroup == 1) { // 1:1 mapping of groups to layers possible
                        nbsLayer = newSong.getLayers().computeIfAbsent(note.getGroupId(), k -> new NbsLayer());
                    } else { // Multiple notes with the same group id, so we need to find an empty layer for each note
                        nbsLayer = null;
                        for (int offset = 0; offset < maxNotesPerGroup; offset++) {
                            nbsLayer = newSong.getLayers().computeIfAbsent(note.getGroupId() * maxNotesPerGroup + offset, k -> new NbsLayer());
                            if (!nbsLayer.getNotes().containsKey(tick)) {
                                break;
                            }
                        }
                        if (nbsLayer == null || nbsLayer.getNotes().containsKey(tick)) {
                            throw new IllegalStateException("Couldn't find empty layer for note with group id " + note.getGroupId() + " at tick " + tick + " after checking " + maxNotesPerGroup + " layers, this should never happen");
                        }
                    }
                }
                if (nbsLayer.getNotes().put(tick, nbsNote) != null) {
                    throw new IllegalStateException("Multiple notes at the same tick and layer after conversion, this should never happen");
                }
            }
        }
        // NBS does not allow for gaps in the layer ids, so we need to fill them with empty layers
        final int highestLayer = newSong.getLayers().keySet().stream().max(Integer::compareTo).orElse(0);
        for (int i = 0; i < highestLayer; i++) {
            if (!newSong.getLayers().containsKey(i)) {
                newSong.getLayers().put(i, new NbsLayer());
            }
        }

        newSong.getCustomInstruments().replaceAll(NbsCustomInstrument::copy);

        if (song.getTempoEvents().getTicks().size() > 1) {
            final int instrumentId = addCustomInstrument(newSong, NbsDefinitions.TEMPO_CHANGER_CUSTOM_INSTRUMENT_NAME);
            final NbsLayer layer = addSilentLayer(newSong, NbsDefinitions.TEMPO_CHANGER_CUSTOM_INSTRUMENT_NAME);
            for (int tempoEventTick : song.getTempoEvents().getTicks()) {
                final NbsNote note = new NbsNote();
                note.setInstrument(instrumentId);
                note.setKey(NbsDefinitions.F_SHARP_4_KEY);
                note.setPitch((short) Math.round(song.getTempoEvents().get(tempoEventTick) * 15F));
                layer.getNotes().put(tempoEventTick, note);
            }
        }

        if (song.getEvents().testEach(NbsSoundStopperEvent.class::isInstance)) {
            final int instrumentId = addCustomInstrument(newSong, NbsDefinitions.SOUND_STOPPER_CUSTOM_INSTRUMENT_NAME);
            final NbsLayer layer = addSilentLayer(newSong, NbsDefinitions.SOUND_STOPPER_CUSTOM_INSTRUMENT_NAME);
            for (int eventTick : song.getEvents().getTicks()) {
                for (Event event : song.getEvents().get(eventTick)) {
                    if (event instanceof NbsSoundStopperEvent) {
                        final NbsSoundStopperEvent soundStopperEvent = (NbsSoundStopperEvent) event;
                        final short startLayer = (short) ((soundStopperEvent.getStartLayer() - 1) * maxNotesPerGroup + 1);
                        final short endLayer = (short) (soundStopperEvent.getEndLayer() * maxNotesPerGroup);

                        final NbsNote note = new NbsNote();
                        note.setInstrument(instrumentId);
                        note.setKey(NbsDefinitions.F_SHARP_4_KEY);
                        note.setPitch(startLayer);
                        note.setPanning(((endLayer & 0xFF) + 100) & 0xFF);
                        note.setVelocity(((endLayer >> 8) + 100) & 0xFF);
                        if (layer.getNotes().put(eventTick, note) != null) {
                            throw new IllegalStateException("Multiple sound stopper events at the same tick and layer after conversion");
                        }
                    }
                }
            }
        }

        addEvents(song, newSong, NbsToggleRainbowEvent.class, NbsDefinitions.TOGGLE_RAINBOW_CUSTOM_INSTRUMENT_NAME);
        addEvents(song, newSong, NbsShowSavePopupEvent.class, NbsDefinitions.SHOW_SAVE_POPUP_CUSTOM_INSTRUMENT_NAME);
        addEvents(song, newSong, NbsToggleBackgroundAccentEvent.class, NbsDefinitions.TOGGLE_BACKGROUND_ACCENT_CUSTOM_INSTRUMENT_NAME);

        newSong.setLayerCount((short) newSong.getLayers().size());
        newSong.setSourceFileName(song.getFileName());

        if (song instanceof NbsSong) {
            final NbsSong nbsSong = (NbsSong) song;
            newSong.setAutoSave(nbsSong.isAutoSave());
            newSong.setAutoSaveInterval(nbsSong.getAutoSaveInterval());
            newSong.setTimeSignature(nbsSong.getTimeSignature());
            newSong.setMinutesSpent(nbsSong.getMinutesSpent());
            newSong.setLeftClicks(nbsSong.getLeftClicks());
            newSong.setRightClicks(nbsSong.getRightClicks());
            newSong.setNoteBlocksAdded(nbsSong.getNoteBlocksAdded());
            newSong.setNoteBlocksRemoved(nbsSong.getNoteBlocksRemoved());
            newSong.setSourceFileName(nbsSong.getSourceFileName());
            newSong.setLoop(nbsSong.isLoop());
            newSong.setMaxLoopCount(nbsSong.getMaxLoopCount());
            newSong.setLoopStartTick(nbsSong.getLoopStartTick());
        } else if (song instanceof McSp2Song) {
            final McSp2Song mcSp2Song = (McSp2Song) song;
            newSong.setAutoSave(mcSp2Song.getAutoSaveInterval() != 0);
            newSong.setAutoSaveInterval(mcSp2Song.getAutoSaveInterval());
            newSong.setMinutesSpent(mcSp2Song.getMinutesSpent());
            newSong.setLeftClicks(mcSp2Song.getLeftClicks());
            newSong.setRightClicks(mcSp2Song.getRightClicks());
            newSong.setNoteBlocksAdded(mcSp2Song.getNoteBlocksAdded());
            newSong.setNoteBlocksRemoved(mcSp2Song.getNoteBlocksRemoved());
        }

        return newSong;
    }

    private static void addEvents(final Song song, final NbsSong newSong, final Class<? extends Event> eventClass, final String instrumentName) {
        if (song.getEvents().testEach(eventClass::isInstance)) {
            final int instrumentId = addCustomInstrument(newSong, instrumentName);
            final NbsLayer layer = addSilentLayer(newSong, instrumentName);
            for (int eventTick : song.getEvents().getTicks()) {
                for (Event event : song.getEvents().get(eventTick)) {
                    if (eventClass.isInstance(event)) {
                        final NbsNote note = new NbsNote();
                        note.setInstrument(instrumentId);
                        note.setKey(NbsDefinitions.F_SHARP_4_KEY);
                        if (layer.getNotes().put(eventTick, note) != null) {
                            throw new IllegalStateException("Multiple events at the same tick and layer after conversion");
                        }
                    }
                }
            }
        }
    }

    private static int addCustomInstrument(final NbsSong song, final String name) {
        final NbsCustomInstrument instrument = new NbsCustomInstrument();
        instrument.setName(name);
        final int instrumentId = song.getVanillaInstrumentCount() + song.getCustomInstruments().size();
        song.getCustomInstruments().add(instrument);
        return instrumentId;
    }

    private static NbsLayer addSilentLayer(final NbsSong song, final String name) {
        final NbsLayer layer = new NbsLayer();
        layer.setName(name);
        layer.setStatus(NbsLayer.Status.LOCKED);
        song.getLayers().put(song.getLayers().size(), layer);
        return layer;
    }

}
