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
package net.raphimc.noteblocklib.player;

import net.raphimc.noteblocklib.model.event.Event;
import net.raphimc.noteblocklib.model.note.Note;
import net.raphimc.noteblocklib.model.song.Song;
import net.raphimc.noteblocklib.util.StringUtil;
import net.raphimc.noteblocklib.util.TimerHack;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

public abstract class SongPlayer {

    private Song song;
    private ScheduledExecutorService scheduler;
    private ScheduledFuture<?> tickTask;
    private float ticksPerSecond;
    private int tick;
    private boolean paused;

    private boolean useCustomScheduler;

    public SongPlayer(final Song song) {
        this.song = song;
    }

    /**
     * Starts playing the song from the beginning.
     */
    public void start() {
        this.start(0);
    }

    /**
     * Starts playing the song from the beginning.
     *
     * @param delayMs The delay in milliseconds before starting the song.
     */
    public void start(final int delayMs) {
        this.start(delayMs, 0);
    }

    /**
     * Starts playing the song from the given tick.
     *
     * @param delayMs The delay in milliseconds before starting the song.
     * @param tick    The tick to start playing from.
     */
    public void start(final int delayMs, final int tick) {
        if (this.isRunning()) {
            this.stop();
        }

        this.ticksPerSecond = this.song.getTempoEvents().getEffectiveTempo(tick);
        this.tick = tick;

        TimerHack.ensureRunning();
        if (!this.useCustomScheduler) {
            this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
                final Thread thread = new Thread(r, "NoteBlockLib Song Player - " + this.song.getTitleOrFileNameOr("No Title"));
                thread.setPriority(Thread.NORM_PRIORITY + 1);
                thread.setDaemon(true);
                return thread;
            });
        }
        this.createTickTask(TimeUnit.MILLISECONDS.toNanos(delayMs));
    }

    /**
     * Stops playing the song.
     */
    public void stop() {
        if (!this.isRunning()) {
            return;
        }

        this.tickTask.cancel(false);
        this.tickTask = null;
        if (!this.useCustomScheduler) {
            this.scheduler.shutdownNow();
            try {
                this.scheduler.awaitTermination(1, TimeUnit.SECONDS);
            } catch (final InterruptedException ignored) {
            }
            this.scheduler = null;
        }
        this.paused = false;
    }

    /**
     * @return Whether the player is in the running state (playing or paused).
     */
    public boolean isRunning() {
        return this.scheduler != null && !this.scheduler.isTerminated() && this.tickTask != null && !this.tickTask.isCancelled();
    }

    /**
     * @return The song that is being played.
     */
    public Song getSong() {
        return this.song;
    }

    /**
     * Sets the song that should be played.<br>
     * Can be called in {@link #onSongFinished()}.
     *
     * @param song The song to play.
     */
    protected void setSong(final Song song) {
        this.song = song;
    }

    /**
     * @return The current tempo in ticks per second.
     */
    public float getCurrentTicksPerSecond() {
        return this.ticksPerSecond;
    }

    /**
     * @return The current tick.
     */
    public int getTick() {
        return this.tick;
    }

    /**
     * Sets the current tick.
     *
     * @param tick The tick to set.
     */
    public void setTick(final int tick) {
        this.tick = tick;
    }

    /**
     * @return The current playback position as a percentage (0-100).
     */
    public float getProgress() {
        return ((float) this.tick / this.song.getNotes().getLengthInTicks()) * 100F;
    }

    /**
     * Sets the current playback position as a percentage (0-100).
     *
     * @param progress The percentage to set the playback position to.
     */
    public void setProgress(final float progress) {
        this.tick = Math.round((progress / 100F) * this.song.getNotes().getLengthInTicks());
    }

    /**
     * @return The current playback position in milliseconds.
     */
    public int getMillisecondPosition() {
        return this.song.tickToMilliseconds(this.tick);
    }

    /**
     * Sets the current playback position in milliseconds.
     *
     * @param milliseconds The time to set the playback position to.
     */
    public void setMillisecondPosition(final int milliseconds) {
        this.tick = this.song.millisecondsToTick(milliseconds);
    }

    /**
     * @return The current playback position formatted as mm:ss or h:mm:ss.
     */
    public String getHumanReadablePosition() {
        return StringUtil.formatDuration(this.getMillisecondPosition());
    }

    /**
     * @return Whether the player is paused.
     */
    public boolean isPaused() {
        return this.paused;
    }

    /**
     * Pauses or resumes the player.
     *
     * @param paused Whether the player should be paused.
     */
    public void setPaused(final boolean paused) {
        this.paused = paused;
    }

    /**
     * Disables the internal scheduler and uses the provided one instead.<br>
     * The provided scheduler won't be shut down when the player is stopped.<br>
     * Set to null to disable builtin scheduling (The tick method has to be called manually then).
     *
     * @param scheduler The scheduler to use for playing the song or null to disable builtin scheduling
     */
    protected void setCustomScheduler(final ScheduledExecutorService scheduler) {
        if (this.isRunning()) {
            throw new IllegalStateException("Cannot set custom scheduler while the player is running");
        }
        this.scheduler = scheduler;
        this.useCustomScheduler = true;
    }

    /**
     * Create the internal tick task.
     *
     * @param initialDelay The initial delay in nanoseconds.
     */
    protected void createTickTask(final long initialDelay) {
        if (this.scheduler != null) {
            if (this.tickTask != null) {
                this.tickTask.cancel(false);
            }
            this.tickTask = this.scheduler.scheduleAtFixedRate(this::tick, initialDelay, (long) (1_000_000_000D / this.ticksPerSecond), TimeUnit.NANOSECONDS);
        }
    }

    /**
     * Called every tick to play the notes.
     */
    protected void tick() {
        try {
            this.preTick();
            try {
                if (this.paused) {
                    return;
                }

                this.playNotes(this.song.getNotes().getOrEmpty(this.tick));
                this.handleEvents(this.song.getEvents().getOrEmpty(this.tick));

                this.tick++;
                if (this.tick >= this.song.getNotes().getLengthInTicks()) {
                    this.onSongFinished();
                    if (!this.isRunning()) {
                        return; // Return if the song player has been stopped in the onSongFinished method
                    }
                }
                if (this.ticksPerSecond != this.song.getTempoEvents().getEffectiveTempo(this.tick)) {
                    this.ticksPerSecond = this.song.getTempoEvents().getEffectiveTempo(this.tick);
                    this.createTickTask((long) (1_000_000_000D / this.ticksPerSecond));
                }
            } finally {
                this.postTick();
            }
        } catch (final Throwable e) {
            if (e.getCause() instanceof InterruptedException) {
                return;
            }
            this.onTickException(e);
        }
    }

    /**
     * Called each tick to play the notes for the current tick.
     *
     * @param notes The notes to play.
     */
    protected abstract void playNotes(final List<Note> notes);

    /**
     * Called each tick to handle the events for the current tick.
     *
     * @param events The events to handle.
     */
    protected void handleEvents(final List<Event> events) {
    }

    /**
     * Called before each tick (Even when paused).
     */
    protected void preTick() {
    }

    /**
     * Called after each tick (Even when paused).
     */
    protected void postTick() {
    }

    /**
     * Called when the song has finished playing. Stops the song player by default.
     */
    protected void onSongFinished() {
        this.stop();
    }

    /**
     * Called when an exception occurs during playback. Stops the song player by default.
     * Override this method to handle exceptions differently.
     *
     * @param e The exception that occurred.
     */
    protected void onTickException(final Throwable e) {
        e.printStackTrace();
        this.stop();
    }

}
