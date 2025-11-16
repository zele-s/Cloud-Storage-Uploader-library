# Environment Variable Setup Guide

This project uses environment variables for configuration. You can set them using a `.env` file or system environment variables.

## Quick Start

### 1. Create the `.env` file

Copy the template and fill in your credentials:

```bash
# In the project root directory (where pom.xml is located)
# Create a file named: .env
```

### 2. Add your credentials to `.env`

```bash
# .env file content

# ==============================================================================
# AZURE BLOB STORAGE (Required for the example)
# ==============================================================================
AZURE_STORAGE_CONNECTION_STRING=DefaultEndpointsProtocol=https;AccountName=YOUR_ACCOUNT;AccountKey=YOUR_KEY;EndpointSuffix=core.windows.net
AZURE_CONTAINER_NAME=your-container-name

# ==============================================================================
# LOCAL STORAGE (Optional)
# ==============================================================================
STORAGE_PATH=E:/temp/storage
STORAGE_PERMISSIONS=rw-r--r--
STORAGE_CREATE_DIRS=true

# ==============================================================================
# OTHER CLOUD PROVIDERS (Optional)
# ==============================================================================
# Add other provider credentials as needed
```

### 3. Where to get Azure credentials

#### Option A: Azure Portal (Recommended)
1. Go to [Azure Portal](https://portal.azure.com)
2. Navigate to your Storage Account
3. Click "Access keys" in the left menu
4. Copy the **Connection string** (it includes everything you need)
5. Create a container in "Containers" section

#### Option B: Azure CLI
```bash
# Get connection string
az storage account show-connection-string \
  --name YOUR_ACCOUNT_NAME \
  --resource-group YOUR_RESOURCE_GROUP

# Create container
az storage container create \
  --name your-container-name \
  --connection-string "YOUR_CONNECTION_STRING"
```

## `.env` File Template

Create a file named `.env` in your project root with this content:

```
# Cloud Uploader Configuration
# IMPORTANT: DO NOT commit this file to version control!

# AZURE BLOB STORAGE
AZURE_STORAGE_CONNECTION_STRING=
AZURE_CONTAINER_NAME=

# LOCAL STORAGE
STORAGE_PATH=
STORAGE_PERMISSIONS=rw-r--r--
STORAGE_CREATE_DIRS=true

# AWS S3
AWS_BUCKET_NAME=
AWS_REGION=us-east-1

# GOOGLE CLOUD STORAGE
GCP_BUCKET_NAME=
GOOGLE_APPLICATION_CREDENTIALS=

# GOOGLE DRIVE
GOOGLE_CREDENTIALS_PATH=
GOOGLE_DRIVE_FOLDER_ID=

# DROPBOX
DROPBOX_ACCESS_TOKEN=
DROPBOX_BASE_PATH=/uploads

# BOX
BOX_ACCESS_TOKEN=
BOX_FOLDER_ID=0

# SHAREPOINT
SHAREPOINT_CLIENT_ID=
SHAREPOINT_CLIENT_SECRET=
SHAREPOINT_TENANT_ID=
SHAREPOINT_SITE_ID=
SHAREPOINT_DRIVE_ID=

# FTP
FTP_HOST=
FTP_PORT=21
FTP_USERNAME=
FTP_PASSWORD=
```

## How it Works

The application loads environment variables in this order:
1. **First**: Check `.env` file in the current directory
2. **Fallback**: Use system environment variables

This means you can:
- Use `.env` for local development (convenient)
- Use system environment variables for production (secure)

## Build and Run

### 1. Install dependencies
```bash
mvn clean install
```

### 2. Run the example
```bash
# From the project root (where .env file is located)
java -jar examples/target/examples-1.0.0-jar-with-dependencies.jar path/to/your/file.txt
```

## Security Best Practices

✅ **DO:**
- Keep `.env` file in `.gitignore`
- Use different `.env` files for dev/staging/prod
- Rotate credentials regularly
- Use Azure Key Vault for production

❌ **DON'T:**
- Commit `.env` to Git
- Share `.env` files via email/Slack
- Store production credentials in `.env`
- Hardcode credentials in source code

## Troubleshooting

### Issue: "environment variable is not set"
**Solution:** 
- Check that `.env` file exists in the directory where you run the JAR
- Verify the variable names are spelled correctly (case-sensitive)
- Ensure no extra spaces around the `=` sign

### Issue: "Connection refused" or "Authentication failed"
**Solution:**
- Verify your connection string is complete and valid
- Check if the container exists in your storage account
- Ensure your account has proper permissions

### Issue: `.env` file not loading
**Solution:**
- Make sure the `.env` file is in the same directory where you execute the JAR
- Or specify the full path: `java -jar examples/target/examples-1.0.0-jar-with-dependencies.jar file.txt`

## Alternative: System Environment Variables

If you prefer not to use `.env` files:

### Windows (PowerShell)
```powershell
$env:AZURE_STORAGE_CONNECTION_STRING="your-connection-string"
$env:AZURE_CONTAINER_NAME="your-container"
java -jar examples/target/examples-1.0.0-jar-with-dependencies.jar file.txt
```

### Linux/Mac
```bash
export AZURE_STORAGE_CONNECTION_STRING="your-connection-string"
export AZURE_CONTAINER_NAME="your-container"
java -jar examples/target/examples-1.0.0-jar-with-dependencies.jar file.txt
```

## Need Help?

Check the main README.md for more information or open an issue on GitHub.

