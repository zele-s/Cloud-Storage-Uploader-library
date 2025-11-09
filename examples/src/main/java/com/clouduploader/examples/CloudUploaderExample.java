package com.clouduploader.examples;

import com.clouduploader.core.StorageConfig;
import com.clouduploader.core.StorageException;
import com.clouduploader.core.StorageFactory;
import com.clouduploader.core.StorageUploader;
import com.clouduploader.core.UploadResult;

import java.io.FileInputStream;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class CloudUploaderExample {

    private static final List<String> VALID_STORAGE_TYPES = Arrays.asList(
        "local", "mount", "s3", "azure", "gcp", "gdrive", "dropbox", "box", "sharepoint", "ftp"
    );

    public static void main(String[] args) {
        if (args.length < 2) {
            printUsage();
            return;
        }

        String storageType = args[0].toLowerCase();
        Path filePath = Paths.get(args[1]);
        
        if (!VALID_STORAGE_TYPES.contains(storageType)) {
            System.out.println("Invalid storage type. Valid types are: " + String.join(", ", VALID_STORAGE_TYPES));
            return;
        }

        // Load configuration from environment
        Map<String, String> configMap = loadConfigFromEnv(storageType);

        try {
            // Create storage configuration
            StorageConfig config = StorageConfig.forType(storageType)
                .withProperties(configMap);

            // Create uploader using the factory
            StorageUploader uploader = StorageFactory.createUploader(config);

            if (!uploader.isReady()) {
                System.out.println("Storage uploader is not properly configured");
                return;
            }

            // Example metadata
            Map<String, String> metadata = Map.of(
                "uploaded-by", "example-app",
                "timestamp", String.valueOf(System.currentTimeMillis())
            );

            // Upload the file
            String destination = filePath.getFileName().toString();
            CompletableFuture<UploadResult> future = uploader.upload(filePath, destination, metadata);

            // Handle the result
            future.thenAccept(result -> {
                System.out.println("Upload successful!");
                System.out.println("Destination: " + result.getDestination());
                System.out.println("Size: " + result.getSize() + " bytes");
                System.out.println("Content Type: " + result.getContentType());
                System.out.println("Identifier: " + result.getIdentifier());
            }).exceptionally(throwable -> {
                System.err.println("Upload failed: " + throwable.getMessage());
                return null;
            }).join(); // Wait for completion in this example

        } catch (StorageException e) {
            System.err.println("Storage error: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("Unexpected error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static Map<String, String> loadConfigFromEnv(String storageType) {
        Map<String, String> config = new HashMap<>();
        
        switch (storageType) {
            case "local" -> {
                config.put("basePath", System.getenv("STORAGE_PATH"));
                String permissions = System.getenv("STORAGE_PERMISSIONS");
                if (permissions != null) {
                    config.put("permissions", permissions);
                }
                config.put("createDirectories", 
                    System.getenv().getOrDefault("STORAGE_CREATE_DIRS", "true"));
            }
            case "mount" -> {
                config.put("basePath", System.getenv("MOUNT_PATH"));
                config.put("subPath", System.getenv("MOUNT_SUBPATH"));
            }
            case "s3" -> {
                config.put("bucket", System.getenv("AWS_BUCKET_NAME"));
                config.put("region", System.getenv().getOrDefault("AWS_REGION", "us-east-1"));
            }
            case "azure" -> {
                config.put("connectionString", System.getenv("AZURE_STORAGE_CONNECTION_STRING"));
                config.put("container", System.getenv("AZURE_CONTAINER_NAME"));
            }
            // ... similar for other providers
        }
        
        return config;
    }

    private static void printUsage() {
        System.out.println("Usage: java CloudUploaderExample <storage-type> <file-path>");
        System.out.println("storage-type: One of " + String.join(", ", VALID_STORAGE_TYPES));
        System.out.println("\nRequired environment variables per storage type:");
        
        System.out.println("\nLocal Storage (local):");
        System.out.println("  STORAGE_PATH - Base path for storing files");
        System.out.println("  STORAGE_PERMISSIONS - POSIX file permissions (optional, e.g. rw-r--r--)");
        System.out.println("  STORAGE_CREATE_DIRS - Create missing directories (optional, default: true)");
        
        System.out.println("\nKubernetes Mount (mount):");
        System.out.println("  MOUNT_PATH - Path to the mounted volume");
        System.out.println("  MOUNT_SUBPATH - Subfolder within mount (optional)");
        System.out.println("\nAWS S3 (s3):");
        System.out.println("  AWS_BUCKET_NAME - S3 bucket name");
        System.out.println("  AWS_REGION - AWS region (optional, defaults to us-east-1)");
        System.out.println("\nAzure Blob Storage (azure):");
        System.out.println("  AZURE_STORAGE_CONNECTION_STRING - Azure Storage connection string");
        System.out.println("  AZURE_CONTAINER_NAME - Azure Blob container name");
        System.out.println("\nGoogle Cloud Storage (gcp):");
        System.out.println("  GCP_BUCKET_NAME - GCP bucket name");
        System.out.println("  GOOGLE_APPLICATION_CREDENTIALS - Path to service account key file");
        System.out.println("\nGoogle Drive (gdrive):");
        System.out.println("  GOOGLE_CREDENTIALS_PATH - Path to OAuth 2.0 credentials file");
        System.out.println("  GOOGLE_DRIVE_FOLDER_ID - Parent folder ID (optional)");
        System.out.println("\nDropbox (dropbox):");
        System.out.println("  DROPBOX_ACCESS_TOKEN - Dropbox API access token");
        System.out.println("  DROPBOX_BASE_PATH - Base path for uploads (optional)");
        System.out.println("\nBox (box):");
        System.out.println("  BOX_ACCESS_TOKEN - Box API access token");
        System.out.println("  BOX_FOLDER_ID - Parent folder ID (optional)");
        System.out.println("\nSharePoint (sharepoint):");
        System.out.println("  SHAREPOINT_CLIENT_ID - Azure AD application client ID");
        System.out.println("  SHAREPOINT_CLIENT_SECRET - Azure AD application client secret");
        System.out.println("  SHAREPOINT_TENANT_ID - Azure AD tenant ID");
        System.out.println("  SHAREPOINT_SITE_ID - SharePoint site ID");
        System.out.println("  SHAREPOINT_DRIVE_ID - SharePoint drive ID");
        System.out.println("\nFTP (ftp):");
        System.out.println("  FTP_HOST - FTP server hostname");
        System.out.println("  FTP_PORT - FTP server port (optional, default: 21)");
        System.out.println("  FTP_USERNAME - FTP username");
        System.out.println("  FTP_PASSWORD - FTP password");
    }

    private static StorageUploader createUploader(String storageType) throws Exception {
        return switch (storageType) {
            case "s3" -> createS3Uploader();
            case "azure" -> createAzureUploader();
            case "gcp" -> createGCPUploader();
            case "gdrive" -> createGoogleDriveUploader();
            case "dropbox" -> createDropboxUploader();
            case "box" -> createBoxUploader();
            case "sharepoint" -> createSharePointUploader();
            case "ftp" -> createFTPUploader();
            default -> throw new IllegalArgumentException("Unsupported storage type: " + storageType);
        };
    }

    private static StorageUploader createS3Uploader() {
        String region = System.getenv().getOrDefault("AWS_REGION", "us-east-1");
        return S3StorageUploader.builder()
            .region(Region.of(region))
            .bucket(System.getenv("AWS_BUCKET_NAME"))
            .build();
    }

    private static StorageUploader createAzureUploader() {
        return AzureBlobStorageUploader.builder()
            .client(new BlobServiceClientBuilder()
                .connectionString(System.getenv("AZURE_STORAGE_CONNECTION_STRING"))
                .buildClient())
            .containerName(System.getenv("AZURE_CONTAINER_NAME"))
            .build();
    }

    private static StorageUploader createGCPUploader() throws Exception {
        Storage storage = StorageOptions.newBuilder()
            .setCredentials(GoogleCredentials.fromStream(
                new FileInputStream(System.getenv("GOOGLE_APPLICATION_CREDENTIALS"))
            ))
            .build()
            .getService();

        return GCPStorageUploader.builder()
            .storage(storage)
            .bucket(System.getenv("GCP_BUCKET_NAME"))
            .build();
    }

    private static StorageUploader createGoogleDriveUploader() throws Exception {
        GoogleCredentials credentials = GoogleCredentials.fromStream(
            new FileInputStream(System.getenv("GOOGLE_CREDENTIALS_PATH"))
        );

        Drive service = new Drive.Builder(
            GoogleNetHttpTransport.newTrustedTransport(),
            GsonFactory.getDefaultInstance(),
            request -> credentials.refreshIfExpired())
            .setApplicationName("Cloud Uploader Example")
            .build();

        return GoogleDriveUploader.builder()
            .driveService(service)
            .parentFolder(System.getenv("GOOGLE_DRIVE_FOLDER_ID")) // Optional
            .build();
    }

    private static StorageUploader createDropboxUploader() {
        DbxRequestConfig config = DbxRequestConfig.newBuilder("cloud-uploader-example").build();
        DbxClientV2 client = new DbxClientV2(config, System.getenv("DROPBOX_ACCESS_TOKEN"));

        return DropboxStorageUploader.builder()
            .client(client)
            .basePath(System.getenv("DROPBOX_BASE_PATH")) // Optional
            .build();
    }

    private static StorageUploader createBoxUploader() {
        BoxAPIConnection api = new BoxAPIConnection(System.getenv("BOX_ACCESS_TOKEN"));

        return BoxStorageUploader.builder()
            .api(api)
            .folderId(System.getenv("BOX_FOLDER_ID")) // Optional
            .build();
    }

    private static StorageUploader createSharePointUploader() throws Exception {
        // Create the MSAL client credential
        IClientCredential credential = ClientCredentialFactory.createFromSecret(
            System.getenv("SHAREPOINT_CLIENT_SECRET")
        );

        // Build the confidential client application
        ConfidentialClientApplication app = ConfidentialClientApplication.builder(
            System.getenv("SHAREPOINT_CLIENT_ID"),
            credential)
            .authority("https://login.microsoftonline.com/" + System.getenv("SHAREPOINT_TENANT_ID"))
            .build();

        // Create the auth provider
        TokenCredentialAuthProvider authProvider = new TokenCredentialAuthProvider(
            Arrays.asList("https://graph.microsoft.com/.default"),
            app.getAuthenticationProvider()
        );

        // Build the Graph client
        GraphServiceClient<Request> graphClient = GraphServiceClient.builder()
            .authenticationProvider(authProvider)
            .buildClient();

        return SharePointStorageUploader.builder()
            .graphClient(graphClient)
            .siteId(System.getenv("SHAREPOINT_SITE_ID"))
            .driveId(System.getenv("SHAREPOINT_DRIVE_ID"))
            .build();
    }

    private static StorageUploader createFTPUploader() {
        return FTPStorageUploader.builder()
            .host(System.getenv("FTP_HOST"))
            .port(Integer.parseInt(System.getenv().getOrDefault("FTP_PORT", "21")))
            .credentials(
                System.getenv("FTP_USERNAME"),
                System.getenv("FTP_PASSWORD")
            )
            .build();
    }
}