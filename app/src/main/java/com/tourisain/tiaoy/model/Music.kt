package com.tourisain.tiaoy.model

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

data class Tuning(
    val name: String,
    val strings: List<String> = emptyList()
)

data class Instrument(
    val id: String,
    val name: String,
    val tunings: List<Tuning>
) {
    val isChromatic: Boolean get() = tunings.all { it.strings.isEmpty() }
}

data class NoteTarget(
    val midi: Int,
    val name: String,
    val octave: Int,
    val frequency: Double,
    val cents: Double,
    val stringIndex: Int?
)

object Music {

    val instruments: List<Instrument> = listOf(
        Instrument(
            id = "guitar",
            name = "Guitar",
            tunings = listOf(
                Tuning("Standard", listOf("E2", "A2", "D3", "G3", "B3", "E4")),
                Tuning("Drop D", listOf("D2", "A2", "D3", "G3", "B3", "E4")),
                Tuning("Open G", listOf("D2", "G2", "D3", "G3", "B3", "D4")),
                Tuning("DADGAD", listOf("D2", "A2", "D3", "G3", "A3", "D4"))
            )
        ),
        Instrument(
            id = "bass",
            name = "Bass",
            tunings = listOf(
                Tuning("Standard", listOf("E1", "A1", "D2", "G2")),
                Tuning("Drop D", listOf("D1", "A1", "D2", "G2"))
            )
        ),
        Instrument(
            id = "ukulele",
            name = "Ukulele",
            tunings = listOf(
                Tuning("Standard", listOf("G4", "C4", "E4", "A4")),
                Tuning("Low G", listOf("G3", "C4", "E4", "A4")),
                Tuning("Baritone", listOf("D3", "G3", "B3", "E4"))
            )
        ),
        Instrument(
            id = "violin",
            name = "Violin",
            tunings = listOf(Tuning("Standard", listOf("G3", "D4", "A4", "E5")))
        ),
        Instrument(
            id = "viola",
            name = "Viola",
            tunings = listOf(Tuning("Standard", listOf("C3", "G3", "D4", "A4")))
        ),
        Instrument(
            id = "cello",
            name = "Cello",
            tunings = listOf(Tuning("Standard", listOf("C2", "G2", "D3", "A3")))
        ),
        Instrument(
            id = "chromatic",
            name = "Chromatic",
            tunings = listOf(Tuning("All notes"))
        )
    )

    val noteNames = arrayOf("C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B")

    fun instrument(id: String): Instrument =
        instruments.firstOrNull { it.id == id } ?: instruments.first()

    fun midiOf(note: String): Int {
        val normalized = note.replace("#", "♯")
        val name = normalized.dropLastWhile { it.isDigit() }
        val octave = normalized.takeLastWhile { it.isDigit() }.toIntOrNull() ?: 4
        val pitchClass = when (name) {
            "C" -> 0
            "C♯" -> 1
            "D" -> 2
            "D♯" -> 3
            "E" -> 4
            "F" -> 5
            "F♯" -> 6
            "G" -> 7
            "G♯" -> 8
            "A" -> 9
            "A♯" -> 10
            "B" -> 11
            else -> 0
        }
        return (octave + 1) * 12 + pitchClass
    }

    fun frequencyOfMidi(midi: Int, a4: Int): Double =
        a4 * 2.0.pow((midi - 69) / 12.0)

    fun nearestMidi(frequency: Double, a4: Int): Int =
        (69 + 12.0 * (ln(frequency / a4) / ln(2.0))).roundToInt()

    fun nameOfMidi(midi: Int): String = noteNames[((midi % 12) + 12) % 12]

    fun octaveOfMidi(midi: Int): Int = midi / 12 - 1

    fun centsBetween(frequency: Double, target: Double): Double =
        1200.0 * ln(frequency / target) / ln(2.0)

    fun targetFor(
        frequency: Double,
        tuning: Tuning,
        a4: Int,
        lockedString: Int? = null
    ): NoteTarget {
        if (tuning.strings.isEmpty()) {
            val midi = nearestMidi(frequency, a4)
            val target = frequencyOfMidi(midi, a4)
            return NoteTarget(
                midi = midi,
                name = nameOfMidi(midi),
                octave = octaveOfMidi(midi),
                frequency = target,
                cents = centsBetween(frequency, target),
                stringIndex = null
            )
        }

        val index = lockedString?.coerceIn(tuning.strings.indices)
            ?: tuning.strings.indices.minByOrNull { i ->
                abs(centsBetween(frequency, frequencyOfMidi(midiOf(tuning.strings[i]), a4)))
            } ?: 0
        val midi = midiOf(tuning.strings[index])
        val target = frequencyOfMidi(midi, a4)
        return NoteTarget(
            midi = midi,
            name = nameOfMidi(midi),
            octave = octaveOfMidi(midi),
            frequency = target,
            cents = centsBetween(frequency, target),
            stringIndex = index
        )
    }

    fun displayName(note: String): String = note

    /** A compact label such as E2, used in string selectors. */
    fun stringLabel(note: String): String = note.replace("#", "♯")
}