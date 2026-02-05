package net.orain.poseroulette.controller;

import lombok.RequiredArgsConstructor;
import net.orain.poseroulette.service.DataService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping( "/api" )
@RequiredArgsConstructor
public class ApiController {

    private final DataService dataService;

    @GetMapping( "/loadingstatus" )
    String getLoadingStatus() {
        String loadingStatus = dataService.getLoadingStatus();
        if ( loadingStatus.equals( "done" ) ) {
            return "<a href='/main.html'>All loaded</a>";
        }
        else {
            return "<div hx-get='/api/loadingstatus' hx-trigger='delay:100ms' hx-target='this' hx-swap='outerHTML'>" + loadingStatus + "</div>";
        }
    }

    @GetMapping( "/images/randomchoice" )
    String getRandomImagesLastOrFirst() {
        return getRandomImages( -1 );
    }

    @GetMapping( "/images/randomchoice/{loadedImageIndex}" )
    String getRandomImages(
            @PathVariable( name = "loadedImageIndex" ) int randomChoiceIndex
    ) {
        DataService.RandomChoice randomChoice = dataService.getRandomImageRefs( randomChoiceIndex );

        StringBuffer sbResult = new StringBuffer();

        int randomImageIndex = 0;
        for ( int randomImageLine = 0; randomImageLine < dataService.getNumberOfRandomImagesLines(); randomImageLine++ ) {
            sbResult.append( "<div class='random_images_line'>" );
            for ( int randomImageCol = 0; randomImageCol < dataService.getNumberOfRandomImagesCols(); randomImageCol++ ) {
                DataService.ImageRef randomImageRef = randomChoice.imageRefs()[randomImageIndex];

                String imgPathEncoded = randomImageRef.path().replace("/", "%2F"); // todo : urlencode !

                sbResult.append( "<div class='random_image_block'>" );

                    sbResult.append( "<div class='random_image'>" )
                                .append("<img class='random_image_miniature' src='")
                                .append("/web/image?path=")
                                .append(imgPathEncoded)
                                .append("' data-fancybox='random' href='")
                                .append("/web/image?path=")
                                .append(imgPathEncoded)
                                .append("' data-caption='Yo'>")
                            .append( "</div>" ); // class= 'random_image'

                    sbResult.append( "<div class='random_image_selection'>" )
                                .append( "<button hx-get='/api/images/select/" ).append( randomChoice.randomChoiceIndex() ).append( "/" ).append( randomImageIndex ).append( "' hx-target='.selected_images' hx-swap='afterbegin'>select</button>" )
                            .append( "</div>" ); // class= 'random_image'

                sbResult.append( "</div>" ); // class='random_image_block'

                randomImageIndex++;
            }
            sbResult.append( "</div>" );    // class = 'random_images_line'
        }

        sbResult.append( "<div class='random_images_change'>" );
        if ( randomChoice.randomChoiceIndex() > 0 ) {
            sbResult.append( "<button hx-get='/api/images/randomchoice/" ).append( randomChoice.randomChoiceIndex() - 1 ).append( "' hx-target='.random_images'>previous</button>" );
        }
        else {
            sbResult.append( "<button disabled>previous</button>" );
        }

        sbResult.append( "<button hx-get='/api/images/randomchoice/" ).append( randomChoice.randomChoiceIndex() + 1 ).append( "' hx-target='.random_images'>next</button>" );

        sbResult.append("""
                        <script>
                             Fancybox.bind('[data-fancybox="random"]', {
                               // Your custom options
                             });
                        </script>
                        """);

        sbResult.append( "</div>" ); // class='random_images_change'

        return sbResult.toString();
    }

    @GetMapping( "/images/select/{choiceIndex}/{imageIndex}" )
    public String selectImage(
            @PathVariable( name = "choiceIndex" ) int randomChoiceIndex,
            @PathVariable( name = "imageIndex" ) int randomImageIndex
    ) {
        DataService.ImageRef selectedImageRef = dataService.getImageInChoice( randomChoiceIndex, randomImageIndex );
        if( selectedImageRef == null ) {
            return "";
        }

        dataService.selectImage( selectedImageRef.loadedImageIndex() );

        return buildSelectedImageBlock( selectedImageRef );
    }

    @GetMapping( "/images/selected" )
    public String getSelectedImages( ) {
        List<DataService.SelectedImage> selectedImages = dataService.getSelectedImageRefs();

        StringBuffer sbResult = new StringBuffer();

        for ( int selectedImageIndex = selectedImages.size() - 1; selectedImageIndex >= 0; selectedImageIndex-- ) {
            DataService.SelectedImage selectedImage = selectedImages.get( selectedImageIndex );
            if ( !selectedImage.isDeleted() )
                sbResult.append( buildSelectedImageBlock( selectedImage.imageRef() ) );
        }
        return sbResult.toString();
    }

    private String buildSelectedImageBlock( DataService.ImageRef selectedImageRef ) {
        StringBuffer sbResult = new StringBuffer();

        String imgPathEncoded = selectedImageRef.path().replace("/", "%2F"); // todo : urlencode !

        sbResult.append( "<div class='image_selected_block'>" );

        sbResult.append( "<div class='selected_image'>" )
                .append("<img class='selected_image_miniature' src='")
                .append("/web/image?path=")
                .append(imgPathEncoded)
                .append("' data-fancybox='selected' href='")
                .append("/web/image?path=")
                .append(imgPathEncoded)
                .append("' data-caption='Yo sel'>")
                .append( "</div>" ); // class= 'selected_image'

        sbResult.append( "</div>" ); // class='image_selected_block'

        return sbResult.toString();

    }
}
