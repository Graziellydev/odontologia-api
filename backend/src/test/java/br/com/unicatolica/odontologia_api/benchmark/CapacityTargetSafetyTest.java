package br.com.unicatolica.odontologia_api.benchmark;

import java.net.URI;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CapacityTargetSafetyTest {
    @Test void recusaBancoRemotoEServidorExterno() {
        assertThrows(IllegalArgumentException.class, () -> CapacityTargetSafety.exigirBancoLocal("jdbc:postgresql://exemplo.invalid/db"));
        assertThrows(IllegalArgumentException.class, () -> CapacityTargetSafety.exigirServidorLocal(URI.create("https://exemplo.invalid")));
        assertDoesNotThrow(() -> CapacityTargetSafety.exigirBancoLocal("jdbc:h2:mem:teste"));
        assertDoesNotThrow(() -> CapacityTargetSafety.exigirServidorLocal(URI.create("http://127.0.0.1:8080")));
    }
}
