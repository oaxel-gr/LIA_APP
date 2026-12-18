package mx.lia.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DirectionClassifierTest {
    @Test fun izquierda() = assertEquals(Direction.LEFT, DirectionClassifier.classify(BoxN(0.05f, 0.3f, 0.2f, 0.8f)))
    @Test fun derecha() = assertEquals(Direction.RIGHT, DirectionClassifier.classify(BoxN(0.8f, 0.3f, 0.95f, 0.8f)))
    @Test fun centro() = assertEquals(Direction.CENTER, DirectionClassifier.classify(BoxN(0.45f, 0.3f, 0.55f, 0.8f)))
    @Test fun cajaAnchaQueCruzaElCentroEsFrente() = assertEquals(Direction.CENTER, DirectionClassifier.classify(BoxN(0.2f, 0.3f, 0.8f, 0.9f)))
}

class DistanceEstimatorTest {
    @Test fun masGrandeEsMasCerca() {
        val near = DistanceEstimator.estimate(Kind.PERSON, BoxN(0.4f, 0.1f, 0.6f, 0.9f))
        val far = DistanceEstimator.estimate(Kind.PERSON, BoxN(0.4f, 0.4f, 0.5f, 0.6f))
        assertTrue(near < far)
    }
    @Test fun redondeaAMedioMetro() {
        val d = DistanceEstimator.estimate(Kind.PERSON, BoxN(0.4f, 0.2f, 0.6f, 0.7f))
        assertEquals(0f, (d * 2) % 1f, 0.001f)
    }
}

class LabelMapperTest {
    @Test fun person() = assertEquals(Kind.PERSON, LabelMapper.map("person"))
    @Test fun desconocidoEsNulo() = assertNull(LabelMapper.map("banana"))
}

class AlertEngineTest {
    private fun det(dir: Direction = Direction.CENTER, dist: Float = 2f, kind: Kind = Kind.PERSON, score: Float = 0.9f) =
        Detection(kind, kind.name.lowercase(), score, BoxN(0.4f, 0.2f, 0.6f, 0.8f), dir, dist)

    @Test fun noAvisaEnElPrimerCuadro() {
        val e = AlertEngine()
        assertNull(e.process(listOf(det()), 0))
    }
    @Test fun avisaAlSegundoCuadroConsecutivo() {
        val e = AlertEngine()
        e.process(listOf(det()), 0)
        assertNotNull(e.process(listOf(det()), 100))
    }
    @Test fun ignoraPuntajeBajo() {
        val e = AlertEngine()
        e.process(listOf(det(score = 0.2f)), 0)
        assertNull(e.process(listOf(det(score = 0.2f)), 100))
    }
    @Test fun noRepiteDentroDelEnfriamiento() {
        val e = AlertEngine()
        e.process(listOf(det(dist = 3f)), 0)
        assertNotNull(e.process(listOf(det(dist = 3f)), 100))
        assertNull(e.process(listOf(det(dist = 3f)), 1_500))
    }
    @Test fun ignoraObjetosLejanos() {
        val e = AlertEngine()
        e.process(listOf(det(dist = 12f)), 0)
        assertNull(e.process(listOf(det(dist = 12f)), 100))
    }
    @Test fun resetLimpiaElEstado() {
        val e = AlertEngine()
        e.process(listOf(det()), 0)
        e.reset()
        assertNull(e.process(listOf(det()), 100))
    }
}

class IntentParserTest {
    @Test fun navegar() {
        val i = IntentParser.parse("Llévame a la farmacia")
        assertTrue(i is LiaIntent.NavigateTo)
    }
    @Test fun queHayAdelante() = assertEquals(LiaIntent.WhatsAhead, IntentParser.parse("¿Qué hay adelante?"))
    @Test fun detener() = assertEquals(LiaIntent.StopNavigation, IntentParser.parse("detén la ruta"))
    @Test fun desconocido() = assertTrue(IntentParser.parse("blablabla") is LiaIntent.Unknown)
}
