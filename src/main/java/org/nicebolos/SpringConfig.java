package org.nicebolos;

import org.nicebolos.dataaaccesslayer.RedisDAO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.spring6.templateresolver.SpringResourceTemplateResolver;
import org.thymeleaf.spring6.view.ThymeleafViewResolver;
import org.thymeleaf.templatemode.TemplateMode;
import org.xml.sax.SAXException;
import org.w3c.dom.Document;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.IOException;
import java.util.Arrays;

@Configuration
@ComponentScan(basePackages = {"org.nicebolos","org.nicebolos.businesslayer","org.nicebolos.dataaccesslayer"})
@EnableAutoConfiguration
@EnableWebMvc
public class SpringConfig implements WebMvcConfigurer {

    ApplicationContext applicationContext;
    Document nicexml;
    private static String home = null;

    public SpringConfig(ApplicationContext applicationContext, EnvManager manager){
        nicexml = manager.getNicexml();
        this.applicationContext = applicationContext;
    }

    public static void main(String[] args){
        if(args.length != 0) home = args[0];
        SpringApplication application = new SpringApplication(SpringConfig.class);
        application.run();
    }

    @Bean(name = "codigoFactory")
    public LettuceConnectionFactory codigoConnectionFactory() {
        return new LettuceConnectionFactory(new RedisStandaloneConfiguration("localhost", 6379));
    }

    @Bean(name="chaveFactory")
    public LettuceConnectionFactory chaveConnectionFactory() {
        RedisStandaloneConfiguration config = new RedisStandaloneConfiguration("localhost", 6379);
        config.setDatabase(1);
        return new LettuceConnectionFactory(config);
    }

    @Bean
    public SpringResourceTemplateResolver htmlTemplateResolver(){
        SpringResourceTemplateResolver templateResolver = new SpringResourceTemplateResolver();
        templateResolver.setApplicationContext(this.applicationContext);
        templateResolver.setPrefix("classpath:");
        templateResolver.setSuffix(".html");
        templateResolver.setTemplateMode(TemplateMode.HTML);
        return templateResolver;
    }

    @Bean
    public SpringResourceTemplateResolver jsTemplateResolver(){
        SpringResourceTemplateResolver templateResolver = new SpringResourceTemplateResolver();
        templateResolver.setApplicationContext(this.applicationContext);
        templateResolver.setPrefix("classpath:");
        templateResolver.setSuffix(".js");
        templateResolver.setTemplateMode(TemplateMode.JAVASCRIPT);
        return templateResolver;
    }
    @Bean
    public ThymeleafViewResolver htmlViewResolver() {
        ThymeleafViewResolver viewResolver = new ThymeleafViewResolver();
        viewResolver.setTemplateEngine(htmlTemplateEngine());
        return viewResolver;
    }
    @Bean
    public ThymeleafViewResolver jsViewResolver() {
        ThymeleafViewResolver viewResolver = new ThymeleafViewResolver();
        viewResolver.setTemplateEngine(jsTemplateEngine());
        return viewResolver;
    }
    @Bean
    public SpringTemplateEngine htmlTemplateEngine(){
        SpringTemplateEngine templateEngine = new SpringTemplateEngine();
        templateEngine.setTemplateResolver(htmlTemplateResolver());
        templateEngine.setEnableSpringELCompiler(true);
        return templateEngine;
    }

    @Bean
    public SpringTemplateEngine jsTemplateEngine(){
        SpringTemplateEngine templateEngine = new SpringTemplateEngine();
        templateEngine.setTemplateResolver(jsTemplateResolver());
        templateEngine.setEnableSpringELCompiler(true);
        return templateEngine;
    }
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry){
        registry.addResourceHandler("/thumbs/**").
                addResourceLocations("file:" + nicexml.getElementsByTagName("ThumbsPath").item(0).getTextContent());
        registry.addResourceHandler("/**").
                addResourceLocations("classpath:static/");
        registry.addResourceHandler("/editor/imagens/**")
                .addResourceLocations("classpath:editor/imagens/");
        registry.addResourceHandler("/editor/**.css")
                .addResourceLocations("classpath:editor/");
        registry.addResourceHandler("/teste/**.css")
                .addResourceLocations("classpath:teste/");
    }
    public static String getHome(){
        return home;
    }
}
