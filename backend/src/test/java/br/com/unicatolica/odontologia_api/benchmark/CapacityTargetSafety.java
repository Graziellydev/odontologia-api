package br.com.unicatolica.odontologia_api.benchmark;

import java.net.URI;

final class CapacityTargetSafety {
    private CapacityTargetSafety() { }
    static void exigirBancoLocal(String url) {
        if (url == null || !url.startsWith("jdbc:h2:mem:"))
            throw new IllegalArgumentException("Benchmark exige H2 em memória");
    }
    static void exigirServidorLocal(URI uri) {
        if (!"http".equals(uri.getScheme()) || !"127.0.0.1".equals(uri.getHost()))
            throw new IllegalArgumentException("Benchmark exige servidor loopback");
    }
}
