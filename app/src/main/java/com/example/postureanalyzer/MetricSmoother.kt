package com.example.postureanalyzer

import java.util.LinkedList
import java.util.Queue

class MetricSmoother(private val windowSize: Int) {
    private val window: Queue<Double> = LinkedList()

    fun add(value: Double?): Double? {
        if (value == null) {
            // Se o valor for nulo (baixa confiança), não adicionamos à média
            // mas podemos retornar nulo para sinalizar que o valor atual não é confiável
            return null
        }

        window.add(value)
        if (window.size > windowSize) {
            window.poll()
        }

        return window.average()
    }

    fun clear() {
        window.clear()
    }
}
