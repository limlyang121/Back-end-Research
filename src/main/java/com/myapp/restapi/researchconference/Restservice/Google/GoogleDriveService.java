package com.myapp.restapi.researchconference.Restservice.Google;

import com.google.api.client.googleapis.auth.oauth2.GoogleCredential;
import com.google.api.client.http.FileContent;
import com.google.api.client.http.HttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.DriveScopes;
import com.google.api.services.drive.model.File;
import com.google.api.services.drive.model.FileList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Collections;
import java.util.List;

@Service
public class GoogleDriveService {
    private static final Logger log = LoggerFactory.getLogger(GoogleDriveService.class);
    private static final String APPLICATION_NAME = "google-drive-demo";
    // Used when GOOGLE_DRIVE_FOLDER_ID is empty: the app finds or creates this folder in My Drive
    private static final String DEFAULT_ROOT_FOLDER_NAME = "ResearchConference";

    private final HttpTransport httpTransport;
    private final JsonFactory jsonFactory;
    private final String clientId;
    private final String clientSecret;
    private final String refreshToken;
    private final String serviceAccountJson;
    private final Resource serviceAccountFile;
    private final Drive drive;
    private String parentFolderId;


    @Autowired
    public GoogleDriveService(HttpTransport httpTransport, JsonFactory jsonFactory,
                              @Value("${google.drive.client-id}") String clientId,
                              @Value("${google.drive.client-secret}") String clientSecret,
                              @Value("${google.drive.refresh-token}") String refreshToken,
                              @Value("${google.drive.folder-id}") String folderId,
                              @Value("${google.drive.service-account-json}") String serviceAccountJson,
                              @Value("${google.drive.service-account-file}") Resource serviceAccountFile)
            throws GeneralSecurityException, IOException {
        this.httpTransport = httpTransport;
        this.jsonFactory = jsonFactory;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.refreshToken = refreshToken;
        this.parentFolderId = folderId.isBlank() ? null : folderId;
        this.serviceAccountJson = serviceAccountJson;
        this.serviceAccountFile = serviceAccountFile;
        this.drive = getDriveService();
    }

    // Folder that holds the "User N" folders; created on first upload if not configured
    private synchronized String parentFolderId() throws IOException {
        if (parentFolderId == null) {
            parentFolderId = createSubFolder("root", DEFAULT_ROOT_FOLDER_NAME);
        }
        return parentFolderId;
    }

    // The key comes from GOOGLE_SERVICE_ACCOUNT_JSON (the JSON itself) if set, otherwise from the key file
    private InputStream openServiceAccountKey() throws IOException {
        if (serviceAccountJson != null && !serviceAccountJson.isBlank()) {
            return new ByteArrayInputStream(serviceAccountJson.getBytes(StandardCharsets.UTF_8));
        }
        if (!serviceAccountFile.exists()) {
            throw new FileNotFoundException("Google service account key not found at '" + serviceAccountFile.getDescription()
                    + "'. Set GOOGLE_SERVICE_ACCOUNT_JSON or GOOGLE_SERVICE_ACCOUNT_FILE, or place the key at secrets/serviceAccount.json");
        }
        return serviceAccountFile.getInputStream();
    }

    private Drive getDriveService() throws GeneralSecurityException, IOException {
        GoogleCredential credential;
        if (!refreshToken.isBlank()) {
            // OAuth: act as a real Google account (works with a normal Gmail Drive)
            credential = new GoogleCredential.Builder()
                    .setTransport(httpTransport)
                    .setJsonFactory(jsonFactory)
                    .setClientSecrets(clientId, clientSecret)
                    .build();
            credential.setRefreshToken(refreshToken);
        } else {
            // Service account (new service accounts cannot store files in a normal My Drive)
            try (InputStream in = openServiceAccountKey()) {
                credential = GoogleCredential.fromStream(in)
                        .createScoped(Collections.singleton(DriveScopes.DRIVE_FILE));
            }
        }
        return new Drive.Builder(httpTransport, jsonFactory, credential)
                .setHttpRequestInitializer(credential)
                .setApplicationName(APPLICATION_NAME)
                .build();
    }

    private java.io.File convertMultipartFileToFile(MultipartFile multipartFile) throws IOException {
        java.io.File file = java.io.File.createTempFile("upload-", ".tmp");
        multipartFile.transferTo(file);
        return file;
    }

    public boolean isAuthenticated() {
        try {
            Drive drive = getDriveService();
            drive.about().get().setFields("kind,user").execute();
            return true;
        } catch (IOException | GeneralSecurityException e) {
            return false;
        }
    }


    public String uploadFile(MultipartFile multipartFile, int userID) {
        java.io.File myFile = null;
        try{
            myFile = convertMultipartFileToFile(multipartFile);

            // Create the subfolder
            String subFolderName = "User "+userID;
            String subFolderId = createSubFolder(parentFolderId(), subFolderName);

            // Upload the file to the subfolder
            File fileMetadata = new File();
            fileMetadata.setName(multipartFile.getOriginalFilename());
            fileMetadata.setParents(Collections.singletonList(subFolderId));

            FileContent mediaContent = new FileContent(null, myFile);
            File uploadedFile = drive.files().create(fileMetadata, mediaContent)
                    .setFields("id")
                    .execute();
            return uploadedFile.getId();

        }catch (Exception e){
            log.error("Google Drive upload failed", e);
            return null;
        } finally {
            if (myFile != null) {
                myFile.delete();
            }
        }
    }

    private String createSubFolder(String folderId, String subFolderName) throws IOException {
        String subFolderId = null;

        // Check if the subfolder already exists
        String query = "mimeType='application/vnd.google-apps.folder' and trashed=false and '" + folderId + "' in parents and name='" + subFolderName + "'";
        FileList result = drive.files().list().setQ(query).execute();
        List<File> files = result.getFiles();
        if (files != null && !files.isEmpty()) {
            subFolderId = files.get(0).getId();
        } else {
            // Create the subfolder
            File fileMetadata = new File();
            fileMetadata.setName(subFolderName);
            fileMetadata.setParents(Collections.singletonList(folderId));
            fileMetadata.setMimeType("application/vnd.google-apps.folder");
            File subFolder = drive.files().create(fileMetadata).setFields("id").execute();
            subFolderId = subFolder.getId();
        }

        return subFolderId;
    }

//    public String createRandomFolder() throws IOException {
//        String folderName = "TestID";
//        String parentFolderId = "1aFIZ3sw9h159h8A46CwsKW1DG3OA7_8k"; // Replace with the ID of your "ResearchData" folder
//        File fileMetadata = new File();
//        fileMetadata.setName(folderName);
//        fileMetadata.setParents(Collections.singletonList(parentFolderId));
//        fileMetadata.setMimeType("application/vnd.google-apps.folder");
//        File folder = drive.files().create(fileMetadata).setFields("id").execute();
//        return folder.getId();
//    }
    private String getFolderId(String folderName, String parentFolderId) throws IOException {
        String query = "mimeType='application/vnd.google-apps.folder' and trashed=false and name='" + folderName + "' and '" + parentFolderId + "' in parents";
        FileList result = drive.files().list().setQ(query).setSpaces("drive").execute();
        List<File> files = result.getFiles();
        if (files != null && !files.isEmpty()) {
            return files.get(0).getId();
        } else {
            throw new FileNotFoundException("Folder not found: " + folderName);
        }
    }

    public byte[] downloadFile(String itemId) {
        try{
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            drive.files().get(itemId).executeMediaAndDownloadTo(outputStream);
            return outputStream.toByteArray();
        }catch (IOException exception){
            System.out.println(exception);
            return null;
        }
    }

    public boolean deleteFile(String fileId) {
        try{
            drive.files().delete(fileId).execute();
            return true;
        }catch (IOException e){
            return false;
        }
    }

}
