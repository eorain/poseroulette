package net.orain.poseroulette.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.orain.poseroulette.service.DataService;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.view.RedirectView;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Date;

@RestController
@RequestMapping( "/web" )
@Slf4j
@RequiredArgsConstructor
public class WebController {

    private final DataService dataService;

    @GetMapping( "/test" )
    public String test( ) {
        Date now = new Date();
        return "test " + now.toString();
    }

    @GetMapping( "/init" )
    public RedirectView init(
            @RequestParam String baseSetsPath,
            @RequestParam( name = "sets") String setsAsSingleString,
            @RequestParam String outputDir,
            @RequestParam( required = false, defaultValue = "user" ) String mode
            ) {
        log.info( "Init" );
        dataService.init( baseSetsPath, setsAsSingleString, outputDir, mode );

        return new RedirectView( "/start.html" );
    }

    @GetMapping(
            value = "/image",
            produces = MediaType.IMAGE_JPEG_VALUE
    )
    public @ResponseBody byte[] getImage( @RequestParam int index ) throws IOException {
        DataService.ImageRef imageRef = dataService.getLoadedImageRef( index );
        String path = imageRef.getPath();
        if (imageRef.isDeleted()) {
            int posLastSeparator = path.lastIndexOf( File.separator );
            if ( posLastSeparator > -1 ) {
                path = path.substring( 0, posLastSeparator + 1 ) + "del" + path.substring( posLastSeparator );
            }
        }
        InputStream in = new FileInputStream( path );
        try {
            return IOUtils.toByteArray(in);
        }
        finally {
            in.close();
        }
    }
}
