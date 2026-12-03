# Customer document upload feature

The frontend now allows optional file uploads on Printing, Photocopy, Scanning, Binding and Lamination service orders. Accepted files are PDF, DOC, DOCX, JPG, JPEG and PNG. The browser limits selection to 5 files, 10 MB per file; the backend enforces the same limits and checks file signatures.

Uploaded files are stored outside the web root in the configured folder (`APP_UPLOAD_DIR`, default `uploads/order-documents`). SQL Server stores file metadata and the order ID. Customers can only list/download documents for their own orders; admins can access order documents.

**Hosting note:** For production hosting, set `APP_UPLOAD_DIR` to a persistent, writable storage location. If the host does not preserve local filesystem files during redeploys or restarts, use private object storage instead. Do not expose this folder as a public static directory.

Admin orders include a **View files** button. It lists the documents for that order and lets the admin choose a file to download.
