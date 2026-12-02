package com.ChazApp.ChazApp.presentacion.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

@Configuration
public class ConfiguracionImagenes implements WebMvcConfigurer {

    private final String ubicacion;

    public ConfiguracionImagenes(@Value("${chazapp.imagenes.directorio:./data/imagenes}") String directorio) {
        String uri = Path.of(directorio).toAbsolutePath().normalize().toUri().toString();
        this.ubicacion = uri.endsWith("/") ? uri : uri + "/";
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/uploads/**").addResourceLocations(ubicacion);
    }
}
