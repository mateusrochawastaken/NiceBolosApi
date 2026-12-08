package org.nicebolos;

import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Classe temporaria para servir a uiteste.html, acredido que nao
 * vai existir na versao final
 */
@Controller
public class MvcController {
    @GetMapping("/")
    public ResponseEntity<Resource> uiTeste(){
        return ResponseEntity.ok().body(new ClassPathResource("/static/uiteste.html"));
    }
}
