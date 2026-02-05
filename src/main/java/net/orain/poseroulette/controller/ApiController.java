package net.orain.poseroulette.controller;

import lombok.RequiredArgsConstructor;
import net.orain.poseroulette.service.DataService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static org.springframework.web.util.HtmlUtils.htmlEscape;

@RestController
@RequestMapping( "/api" )
@RequiredArgsConstructor
public class ApiController {

    private final DataService dataService;

    @GetMapping("/loadingstatus")
    String getLoadingStatus() {
        String loadingStatus = dataService.getLoadingStatus();
        if (loadingStatus.equals("done")) {
            return "<a href='/main.html'>All loaded</a>";
        } else {
            return "<div hx-get='/api/loadingstatus' hx-trigger='load delay:100ms' hx-target='this' hx-swap='outerHTML'>" + loadingStatus + "</div>";
        }
    }

    @GetMapping("/images/randomchoice")
    String getRandomImagesLastOrFirst() {
        return getRandomImages(-1);
    }

    @GetMapping("/images/randomchoice/{loadedImageIndex}")
    String getRandomImages(
            @PathVariable(name = "loadedImageIndex") int randomChoiceIndex
    ) {
        DataService.RandomChoice randomChoice = dataService.getRandomImageRefs(randomChoiceIndex);

        StringBuffer sbResult = new StringBuffer();

        int randomImageIndex = 0;
        for (int randomImageLine = 0; randomImageLine < dataService.getNumberOfRandomImagesLines(); randomImageLine++) {
            sbResult.append("<div class='random_images_line'>");
            for (int randomImageCol = 0; randomImageCol < dataService.getNumberOfRandomImagesCols(); randomImageCol++) {
                DataService.ImageRef randomImageRef = randomChoice.imageRefs()[randomImageIndex];

                sbResult.append( buildRandomImageBlock( randomImageRef ));

                randomImageIndex++;
            }
            sbResult.append("</div>");    // class = 'random_images_line'
        }

        sbResult.append("<div class='random_images_change'>");
        if (randomChoice.randomChoiceIndex() > 0) {
            sbResult.append("<button hx-get='/api/images/randomchoice/").append(randomChoice.randomChoiceIndex() - 1).append("' hx-target='.random_images'>previous</button>");
        } else {
            sbResult.append("<button disabled>previous</button>");
        }

        sbResult.append("<button hx-get='/api/images/randomchoice/").append(randomChoice.randomChoiceIndex() + 1).append("' hx-target='.random_images'>next</button>");

        sbResult.append("""
                <script>
                     Fancybox.bind('[data-fancybox="random"]', {
                       // Your custom options
                     });
                </script>
                """);

        sbResult.append("</div>"); // class='random_images_change'

        return sbResult.toString();
    }

    @GetMapping( "/images/delete/{loadedImageIndex}" )
    public String deleteImage(
            @PathVariable int loadedImageIndex
    ) {
        DataService.ImageRef deletedImageRef = dataService.deleteImage( loadedImageIndex );
        if ( deletedImageRef == null ) {
            return "";
        }
        return buildRandomImageBlock( deletedImageRef );
    }

    @GetMapping( "/images/undelete/{loadedImageIndex}" )
    public String undeleteImage(
            @PathVariable int loadedImageIndex
    ) {
        DataService.ImageRef undeletedImageRef = dataService.undeleteImage( loadedImageIndex );
        if ( undeletedImageRef == null ) {
            return "";
        }
        return buildRandomImageBlock( undeletedImageRef );
    }

    private String buildRandomImageBlock(DataService.ImageRef randomImageRef ) {
        StringBuffer sbResult = new StringBuffer();

        sbResult.append("<div class='random_image_block' id='random_image_block_" ).append( randomImageRef.getLoadedImageIndex() ).append( "'>");

        sbResult.append("<div class='random_image'>")
                .append("<img class='random_image_miniature" );
        if (randomImageRef.isDeleted() ) {
            sbResult.append( " deleted_image" );
        }
        sbResult.append( "' src='")
                .append("/web/image?index=")
                .append(randomImageRef.getLoadedImageIndex())
                .append("' data-fancybox='random' href='")
                .append("/web/image?index=")
                .append(randomImageRef.getLoadedImageIndex())
                .append("' data-caption='" + cleanupForHTML(randomImageRef.getPath()) + "'>")
                .append("</div>"); // class= 'random_image'

        sbResult.append("<div class='random_image_selection'>");
        if ( !randomImageRef.isDeleted() ) {
            sbResult.append("<button hx-get='/api/images/select/").append(randomImageRef.getLoadedImageIndex()).append("' hx-target='.selected_images' hx-swap='afterbegin'>select</button>");
        }
        if (dataService.isAdminMode()) {
            if (randomImageRef.isDeleted()) {
                sbResult.append("<button hx-get='/api/images/undelete/").append(randomImageRef.getLoadedImageIndex()).append("' hx-target='#random_image_block_").append(randomImageRef.getLoadedImageIndex()).append("' hx-swap='outerHTML'>undelete</button>");
            }
            else {
                sbResult.append("<button hx-get='/api/images/delete/").append(randomImageRef.getLoadedImageIndex()).append("' hx-target='#random_image_block_").append(randomImageRef.getLoadedImageIndex()).append("' hx-swap='outerHTML' hx-confirm='Sure?'>delete</button>");
            }
        }
        sbResult.append("</div>"); // class= 'random_image'

        sbResult.append("</div>"); // class='random_image_block'

        return sbResult.toString();
    }

    @GetMapping("/images/select/{loadedImageIndex}")
    public String selectImage(
            @PathVariable int loadedImageIndex
    ) {
        DataService.ImageRef selectedImageRef = dataService.getLoadedImageRef(loadedImageIndex);
        if (selectedImageRef == null) {
            return "";
        }

        int imageIndexInSelection = dataService.selectImage(loadedImageIndex);

        return buildSelectedImageBlock(selectedImageRef, imageIndexInSelection);
    }

    @GetMapping("/images/selected")
    public String getSelectedImages() {
        List<DataService.SelectedImage> selectedImages = dataService.getSelectedImageRefs();

        StringBuffer sbResult = new StringBuffer();

        for (int imageIndexInSelection = selectedImages.size() - 1; imageIndexInSelection >= 0; imageIndexInSelection--) {
            DataService.SelectedImage selectedImage = selectedImages.get(imageIndexInSelection);
            if (!selectedImage.isDeleted())
                sbResult.append(buildSelectedImageBlock(selectedImage.getImageRef(), imageIndexInSelection));
        }

        sbResult.append("""
                <script>
                     Fancybox.bind('[data-fancybox="selected"]', {
                       // Your custom options
                     });
                </script>
                """);

        return sbResult.toString();
    }

    private String buildSelectedImageBlock(DataService.ImageRef selectedImageRef, int imageIndexInSelection) {
        StringBuffer sbResult = new StringBuffer();

        sbResult.append("<div class='selected_image_block' id='selected_image_" ).append( imageIndexInSelection ).append( "'>");

        sbResult.append("<div class='selected_image'>")
                .append("<img class='selected_image_miniature' src='")
                .append("/web/image?index=")
                .append(selectedImageRef.getLoadedImageIndex())
                .append("' data-fancybox='selected' href='")
                .append("/web/image?index=")
                .append(selectedImageRef.getLoadedImageIndex())
                .append("' data-caption='[sel] " + cleanupForHTML(selectedImageRef.getPath()) + "'>")
                .append("</div>"); // class= 'selected_image'

        sbResult.append("<div class='selected_image_tools'>")
                .append("<button hx-get='/api/images/deselect/").append(imageIndexInSelection).append("' hx-target='#selected_image_" ).append( imageIndexInSelection ).append( "' hx-swap='outerHTML' hx-confirm='Sure ?'>remove</button>")
                .append("</div>"); // class= 'random_image'

        sbResult.append("</div>"); // class='image_selected_block'

        return sbResult.toString();

    }

    private String cleanupForHTML(String text) {
        return htmlEscape( text );
    }

    @GetMapping("/images/deselect/{imageIndexInSelection}")
    public String deselectImage(
            @PathVariable int imageIndexInSelection
    ) {
        dataService.deselectImage( imageIndexInSelection );
        return "";
    }
}
