package net.orain.poseroulette.service;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FilenameUtils;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Service
@Slf4j
public class DataService {

    private Random random;
    private String outputDir;

    public record ImageRef(
            int loadedImageIndex,
            String path,
            boolean isDeleted
    ) {}

    private List<ImageRef> loadedImages;

    public record RandomChoice(
            int randomChoiceIndex,
            ImageRef[] imageRefs
    ) {}

    @Getter
    private int numberOfRandomImagesCols = 5;
    @Getter
    private int numberOfRandomImagesLines = 2;


    @Getter
    private String loadingStatus = "loading...";
    private int numberOfLoadedImages;

    private List<RandomChoice> pastRandomChoices;

    public record SelectedImage(
            ImageRef imageRef,
            boolean isDeleted
    ) {}

    @Getter
    List<SelectedImage> selectedImageRefs;

    public void init( String baseSetsPath, String setsAsSingleString, String outpuDir ) {
        this.outputDir = outpuDir;
        this.random = new Random();

        pastRandomChoices = new ArrayList<>();
        selectedImageRefs = new ArrayList<>();

        loadedImages = new ArrayList<>();
        numberOfLoadedImages = 0;

        String[] sets = setsAsSingleString.split( "," );
        for( String set : sets ) {
            loadSet( baseSetsPath, set );
        }

        loadingStatus = "done";
    }

    private void loadSet( String baseSetsPath, String set ) {
        log.info( "loading images from {}", set );
        File fDir = new File( baseSetsPath, set );

        for ( File f : fDir.listFiles() ) {
            try {
                if ( f.isDirectory() )
                    continue;

                String filename = f.getCanonicalPath();

                String ext = FilenameUtils.getExtension( filename ).toLowerCase();
                if ( !switch ( ext ) {
                        case "jpg" -> true;
                        case "jpeg" -> true;
                        case "png" -> true;
                        case "webp" -> true;
                        default -> false;
                    } ) {
                    continue;
                }

                loadedImages.add( new ImageRef( numberOfLoadedImages, filename, false ) );
                numberOfLoadedImages++;

                if ( numberOfLoadedImages % 10 == 0 ) {
                    String message = "loaded " + numberOfLoadedImages + " images ... loading";
                    log.info( message );
                    loadingStatus = message;
                }
            }
            catch( IOException ex ) {
                // nothing to do... simply continue the loop
            }
        }
    }

    /////////////////////////////////////////////////////////////////


    public RandomChoice getRandomImageRefs( int pastRandomChoiceIndex ) {
        // requesting a past random choice ?
        if ( pastRandomChoiceIndex >= 0 && pastRandomChoiceIndex < pastRandomChoices.size() ) {
            return pastRandomChoices.get( pastRandomChoiceIndex );
        }

        if ( pastRandomChoiceIndex == -1 && pastRandomChoices.size() > 0 ) {
            return pastRandomChoices.get( pastRandomChoices.size() - 1 );   // return the last one
        }

        // requesting a new choice, create one !
        // note: this is alsao the case when pastRandomChoiceIndex == -1
        ImageRef[] newRandomImagesChoice = new ImageRef[ numberOfRandomImagesLines * numberOfRandomImagesCols ];
        for ( int idxRandomImage = 0; idxRandomImage < numberOfRandomImagesLines * numberOfRandomImagesCols; idxRandomImage++ ) {
            int randomIndex = random.nextInt( loadedImages.size() );
            newRandomImagesChoice[ idxRandomImage ] = loadedImages.get( randomIndex );
            // System.out.println( "idx=" + idxRandomImage + " <-- img_" + randomIndex );
        }

        RandomChoice newRandomChoice = new RandomChoice( pastRandomChoices.size(), newRandomImagesChoice );
        pastRandomChoices.add( newRandomChoice );
        return newRandomChoice;
    }

    public ImageRef getImageInChoice( int randomChoiceIndex, int randomImageIndex ) {
        if ( randomChoiceIndex < 0 || randomChoiceIndex >= pastRandomChoices.size() ) {
            return null;
        }

        RandomChoice randomChoice = pastRandomChoices.get( randomChoiceIndex );

        if ( randomImageIndex < 0 || randomImageIndex >= randomChoice.imageRefs().length ) {
            return null;
        }

        return randomChoice.imageRefs()[ randomImageIndex ];
    }

    /// ///////////////////////////////////////////////

    public void selectImage( int selectedImageIndex ) {
        if ( selectedImageIndex < 0 ||  selectedImageIndex >= loadedImages.size() ) {
            return;
        }

        ImageRef selectedImageRef = loadedImages.get( selectedImageIndex );
        selectedImageRefs.add( new SelectedImage( selectedImageRef, false ) );

        // TODO: copy the image in the output directory
    }
}
