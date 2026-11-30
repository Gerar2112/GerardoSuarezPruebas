package com.fca.desarrollo.unitarias;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class CalculadoraTest {

    private Calculadora calculadora;

    @BeforeEach
    void setUp() {
        calculadora = new Calculadora();
    }

    // ==========================================
    // PRUEBAS PARA EL MÉTODO SUMA
    // ==========================================

    @Test
    @DisplayName("Suma de dos números positivos")
    void testSumaPositivos() {
        assertEquals(5.0, calculadora.suma(2, 3), 0.0001);
    }

    @Test
    @DisplayName("Suma de dos números negativos")
    void testSumaNegativos() {
        assertEquals(-10.0, calculadora.suma(-4, -6), 0.0001);
    }

    @Test
    @DisplayName("Suma de un número positivo y un negativo")
    void testSumaPositivoYNegativo() {
        assertEquals(6.0, calculadora.suma(10, -4), 0.0001);
    }

    @Test
    @DisplayName("Suma con elemento neutro (cero)")
    void testSumaConCero() {
        assertEquals(7.0, calculadora.suma(7, 0), 0.0001);
    }

    @Test
    @DisplayName("Suma de números con decimales")
    void testSumaDecimales() {
        assertEquals(5.6, calculadora.suma(2.5, 3.1), 0.0001);
    }

    // ==========================================
    // PRUEBAS PARA EL MÉTODO RESTA
    // ==========================================

    @Test
    @DisplayName("Resta con resultado positivo")
    void testRestaResultadoPositivo() {
        assertEquals(6.0, calculadora.resta(10, 4), 0.0001);
    }

    @Test
    @DisplayName("Resta con resultado negativo")
    void testRestaResultadoNegativo() {
        assertEquals(-5.0, calculadora.resta(3, 8), 0.0001);
    }

    @Test
    @DisplayName("Resta sustrayendo un número negativo")
    void testRestaConNegativo() {
        assertEquals(7.0, calculadora.resta(5, -2), 0.0001);
    }

    @Test
    @DisplayName("Resta con cero")
    void testRestaConCero() {
        assertEquals(9.0, calculadora.resta(9, 0), 0.0001);
        assertEquals(-9.0, calculadora.resta(0, 9), 0.0001);
    }

    @Test
    @DisplayName("Resta de números iguales (resultado cero)")
    void testRestaNumerosIguales() {
        assertEquals(0.0, calculadora.resta(4, 4), 0.0001);
    }

    // ==========================================
    // PRUEBAS PARA EL MÉTODO MULTIPLICA
    // ==========================================

    @Test
    @DisplayName("Multiplicación de dos números positivos")
    void testMultiplicaPositivos() {
        assertEquals(20.0, calculadora.multiplica(4, 5), 0.0001);
    }

    @Test
    @DisplayName("Multiplicación con signos negativos")
    void testMultiplicaConNegativos() {
        assertEquals(-12.0, calculadora.multiplica(-3, 4), 0.0001);
        assertEquals(12.0, calculadora.multiplica(-3, -4), 0.0001);
    }

    @Test
    @DisplayName("Multiplicación por cero (elemento absorbente)")
    void testMultiplicaPorCero() {
        assertEquals(0.0, calculadora.multiplica(8, 0), 0.0001);
    }

    @Test
    @DisplayName("Multiplicación por uno (elemento neutro)")
    void testMultiplicaPorUno() {
        assertEquals(9.0, calculadora.multiplica(9, 1), 0.0001);
    }

    @Test
    @DisplayName("Multiplicación con números decimales")
    void testMultiplicaDecimales() {
        assertEquals(5.0, calculadora.multiplica(2.5, 2), 0.0001);
    }

    // ==========================================
    // PRUEBAS PARA EL MÉTODO DIVIDE
    // ==========================================

    @Test
    @DisplayName("División exacta")
    void testDivideExacta() {
        assertEquals(5.0, calculadora.divide(10, 2), 0.0001);
    }

    @Test
    @DisplayName("División con resultado decimal")
    void testDivideConDecimales() {
        assertEquals(2.5, calculadora.divide(5, 2), 0.0001);
    }

    @Test
    @DisplayName("División con cero en el numerador")
    void testDivideNumeradorCero() {
        assertEquals(0.0, calculadora.divide(0, 5), 0.0001);
    }

    @Test
    @DisplayName("División aplicando ley de signos")
    void testDivideConNegativos() {
        assertEquals(-5.0, calculadora.divide(-10, 2), 0.0001);
        assertEquals(5.0, calculadora.divide(-10, -2), 0.0001);
    }

    @Test
    @DisplayName("División entre cero (retorna infinito en double)")
    void testDivideEntreCero() {
        double resultado = calculadora.divide(10, 0);
        assertTrue(Double.isInfinite(resultado), "La división entre cero en double debe dar infinito");
        assertEquals(Double.POSITIVE_INFINITY, resultado);
    }
}
