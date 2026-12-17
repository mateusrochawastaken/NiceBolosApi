package org.nicebolos;

import jakarta.servlet.http.HttpServletRequest;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.w3c.dom.Document;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
    Classe dedicada a servir tanto a uiteste.html, que talvez seja temporaria,
    quanto a index.html do editor de cardapio, que é permanente
 */
@Controller
public class MvcController {

    EnvManager manager;

    Logger logger;
    Document nicexml;

    public MvcController(EnvManager manager){
        logger = LogManager.getLogger(ApiController.class);
        nicexml = manager.getNicexml();
        this.manager = manager;
    }

    @GetMapping("/")
    public String login(){
        return "/login/login.html";
    }
    @GetMapping("/login.js")
    public String loginJs(HttpServletRequest request,Model model){
        String url = request.getRequestURL().toString();
        Pattern barraPattern = Pattern.compile("/");
        Matcher barraMatcher = barraPattern.matcher(url);
        barraMatcher.find();
        barraMatcher.find();
        barraMatcher.find();
        String APIHOST = url.substring(0,barraMatcher.start());
        model.addAttribute("APIHOST",APIHOST);
        return "/login/login.js";
    }
    @GetMapping("/teste")
    public String uiTeste(){
        return "/teste/uiteste.html";
    }
    @GetMapping("/teste/cardapio.js")
    public String cardapioJs(HttpServletRequest request,Model model){
        String url = request.getRequestURL().toString();
        Pattern barraPattern = Pattern.compile("/");
        Matcher barraMatcher = barraPattern.matcher(url);
        barraMatcher.find();
        barraMatcher.find();
        barraMatcher.find();
        String APIHOST = url.substring(0,barraMatcher.start());
        model.addAttribute("APIHOST",APIHOST);
        return "/teste/cardapio.js";
    }
    @GetMapping("/editor")
    public String editor(@RequestParam(name = "senha") String senha, Model model){
        String senhaXML =  nicexml.getElementsByTagName("SenhaEditor").item(0).getTextContent();
        if(senha.equals(senhaXML)){
            model.addAttribute("maincss","/editor/main.css");
            model.addAttribute("engrenagemcss","/editor/engrenagem.css");
            model.addAttribute("js","/editor/main.js?senha=" + senhaXML);
            return "/editor/index.html";
        }
        return "";
    }
    @GetMapping("/editor/main.js")
    public String getJs(HttpServletRequest request, @RequestParam(name = "senha")String senha,Model model){
        String senhaXML =  nicexml.getElementsByTagName("SenhaEditor").item(0).getTextContent();
        if(senha.equals(senhaXML)){
            String url = request.getRequestURL().toString();
            Pattern barraPattern = Pattern.compile("/");
            Matcher barraMatcher = barraPattern.matcher(url);
            barraMatcher.find();
            barraMatcher.find();
            barraMatcher.find();
            String APIHOST = url.substring(0,barraMatcher.start());
            model.addAttribute("APIHOST",APIHOST);
            model.addAttribute("senha",senha);
            logger.trace("APIHOST:" + APIHOST);
            return "/editor/main.js";
        }
        return "";
    }
}
