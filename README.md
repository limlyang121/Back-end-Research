The reason for few commit is because i create new repo when i want to upload   
to check all my commit (from start until my first commit in here), please check   
https://github.com/limlyang121/Research_Conference   



# MyProject
 Practicing Coding (Full Stack).


**To do:**
Enchance User Experience and Touch up Landing page and System UI   



**Technologies Used:**  
[Spring, React.js, PostGreSQL, RESTful API]  
Security:  
[Spring Security, Json Web Token, RBAC, Bcrypt]  
Server:  
[Google Cloud Console -Google Drive]  
Other:  
[DTO, Git, Maven]  
Hosting:
[Heroku, Render]
Documentation:   
[Swagger]


Google Drive Link :  
https://drive.google.com/drive/folders/1aFIZ3sw9h159h8A46CwsKW1DG3OA7_8k?usp=share_link  

**Install**  
1. Java just run Maven with ```./mvnw spring-boot:run```  
2. For React.js, Run   
```npm install``` lastly, run with  ```npm start```   
Run this line if material/ui is causing problem   
```npm config set legacy-peer-deps true``` then do   
```npm install``` lastly, run with  ```npm start```   


***Set up***   

For PostgreSQL set-up, can skip since i'm already hosting in render    
but since it a free tier, speed might be slower than Local  
To setup locally, just need to grab the script name ```postgreSQL.sql``` in the project and use it.     

***Configuration / secrets***   

No credentials are stored in the repository. They are read from environment variables:   

| Variable | Purpose |
|---|---|
| `DB_URL` | JDBC URL, e.g. `jdbc:postgresql://localhost:5432/research` |
| `DB_USERNAME` / `DB_PASSWORD` | Database login |
| `JWT_SECRET` | Base64 key for signing JWTs (`openssl rand -base64 48`) |
| `GOOGLE_SERVICE_ACCOUNT_FILE` | Optional. Location of the Google service-account key; defaults to `file:secrets/serviceAccount.json` |
| `GOOGLE_SERVICE_ACCOUNT_JSON` | Optional. The whole service-account key JSON as one variable (for hosts without secret files, e.g. Heroku). Takes priority over the file |

For local development:   
1. Copy `.env.example` to `.env` and fill in the values (`.env` is git-ignored).   
2. Put the Google service-account key at `secrets/serviceAccount.json` (git-ignored).   
3. Run ```./mvnw spring-boot:run``` from the project root.   

In production (e.g. Render), set the same variables in the host's environment settings and
upload the key as a Secret File, then set `GOOGLE_SERVICE_ACCOUNT_FILE=file:/etc/secrets/serviceAccount.json`
(on Heroku, set `GOOGLE_SERVICE_ACCOUNT_JSON` to the key file's contents instead).   

Tests use an in-memory H2 database and need no secrets: ```./mvnw verify```   



to change to Local Back-end, just switch the url in the ```AxiosUrl.js```   
![image](https://user-images.githubusercontent.com/103249985/236638817-7d4d666b-bbc0-47a7-b2a8-c5f2d415f0a6.png)   

