package net.orain.poseroulette.service;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.FilenameUtils;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Service
@Slf4j
public class DataService {

    private Random random;
    private String outputDir;

    @Getter
    private boolean isAdminMode;

    @AllArgsConstructor
    public static class ImageRef {
        @Getter
        private int loadedImageIndex;

        @Getter
        private String path;

        @Getter
        protected boolean isDeleted;
    }

    private List<ImageRef> loadedImages;

    public record RandomChoice(
            int randomChoiceIndex,
            ImageRef[] imageRefs
    ) {}

    @Getter
    private final int numberOfRandomImagesCols = 5;
    @Getter
    private final int numberOfRandomImagesLines = 2;


    @Getter
    private String loadingStatus = "loading...";
    private int numberOfLoadedImages;

    private List<RandomChoice> pastRandomChoices;

    @AllArgsConstructor
    public static class SelectedImage {
        @Getter
        private ImageRef imageRef;

        @Getter
        protected boolean isDeleted;
    }

    @Getter
    List<SelectedImage> selectedImageRefs;

    @Async
    public void init( String baseSetsPath, String setsAsSingleString, String outpuDir, String mode ) {
        this.outputDir = outpuDir;
        this.isAdminMode = mode.equals( "admin" );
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

        if ( !fDir.exists() ) {
            System.out.println( "---> directory does not exist" );
            return;
        }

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

                if ( numberOfLoadedImages > 1000 ) {    // for debugging
                    break;
                }
            }
            catch( IOException ex ) {
                // nothing to do... simply continue the loop
            }
        }
    }

    /////////////////////////////////////////////////////////////////

    public ImageRef getLoadedImageRef( int loadedImageIndex ) {
        if ( loadedImageIndex < 0 || loadedImageIndex > loadedImages.size() )
            return null;

        return loadedImages.get( loadedImageIndex );
    }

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
            for ( int idxAttempt = 0; idxAttempt < 1000; idxAttempt++ ) {
                int randomIndex = random.nextInt( loadedImages.size() );

                ImageRef randomImageRef = loadedImages.get( randomIndex );
                if ( randomImageRef.isDeleted ) {
                    continue;   // do not use this !
                }

                if (selectedImageRefs.stream()
                        .anyMatch(sir -> sir.imageRef == randomImageRef )
                ) {
                    continue;   // do not offer an already selected image
                }

                newRandomImagesChoice[ idxRandomImage ] = randomImageRef;
                break;  // use it !
            }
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

    public ImageRef deleteImage( int loadedImageIndex ) {
        if ( loadedImageIndex < 0 || loadedImageIndex >= loadedImages.size() ) {
            return null;
        }

        ImageRef imageRefToDelete = loadedImages.get( loadedImageIndex );
        imageRefToDelete.isDeleted = true;

        // move the image to the del sub-directory
        try {

            File sourceFile = new File(imageRefToDelete.getPath());
            File sourceParentFile = sourceFile.getParentFile();
            File targetDirectory = new File(sourceParentFile.getCanonicalPath() + "/del");

            FileUtils.moveFileToDirectory( sourceFile, targetDirectory, false );
        } catch (IOException e) {
            e.printStackTrace();
        }

        return imageRefToDelete;
    }

    public ImageRef undeleteImage( int loadedImageIndex ) {
        if ( loadedImageIndex < 0 || loadedImageIndex >= loadedImages.size() ) {
            return null;
        }

        ImageRef imageRefToUndelete = loadedImages.get( loadedImageIndex );
        imageRefToUndelete.isDeleted = false;

        // move the image from the del sub-directory
        try {
            String deletedPath = imageRefToUndelete.getPath();
            int posLastSeparator = deletedPath.lastIndexOf( File.separator );
            if ( posLastSeparator > -1 ) {
                deletedPath = deletedPath.substring( 0, posLastSeparator + 1 ) + "del" + deletedPath.substring( posLastSeparator );
            }

            FileUtils.moveFile( new File( deletedPath ), new File( imageRefToUndelete.getPath() ) );
        } catch (IOException e) {
            e.printStackTrace();
        }

        return imageRefToUndelete;
    }

    /// ///////////////////////////////////////////////

    public int selectImage( int selectedImageIndex ) {
        if ( selectedImageIndex < 0 ||  selectedImageIndex >= loadedImages.size() ) {
            return -1;
        }

        ImageRef selectedImageRef = loadedImages.get( selectedImageIndex );
        selectedImageRefs.add( new SelectedImage( selectedImageRef, false ) );

        // copy the image in the output directory
        Path source = Path.of( selectedImageRef.getPath() );
        Path destination = Paths.get( outputDir, String.valueOf( selectedImageRef.getLoadedImageIndex() ) + ".jpg" );

        try {
            // Copy file, replacing existing file if it exists
            Files.copy(source, destination, StandardCopyOption.REPLACE_EXISTING);
            System.out.println("File copied successfully.");
        } catch (Exception e) {
            e.printStackTrace();
        }

        return selectedImageRefs.size() - 1;    // index of the selected image
    }

    public void deselectImage( int imageIndexInSelection ) {
        if ( imageIndexInSelection < 0 || imageIndexInSelection >= selectedImageRefs.size() )
            return;

        SelectedImage selectedImageToDeselect = selectedImageRefs.get( imageIndexInSelection );
        selectedImageToDeselect.isDeleted = true;

        Path destination = Paths.get( outputDir, String.valueOf( selectedImageToDeselect.getImageRef().getLoadedImageIndex() ) + ".jpg" );
        try {
            Files.delete( destination );
        }
        catch (IOException e) {
            e.printStackTrace();
        }
    }
}
