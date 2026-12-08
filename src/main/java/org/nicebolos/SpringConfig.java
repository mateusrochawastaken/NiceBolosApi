package org.nicebolos;

import org.nicebolos.dataaaccesslayer.RedisDAO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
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
    Document nicexml;
    private static String home = null;

    public SpringConfig(EnvManager manager){
        nicexml = manager.getNicexml();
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
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry){
        registry.addResourceHandler("/thumbs/**").
                addResourceLocations("file:" + nicexml.getElementsByTagName("ThumbsPath").item(0).getTextContent());
        registry.addResourceHandler("/**").
                addResourceLocations("classpath:static/");
    }
    public static String getHome(){
        return home;
    }
}
