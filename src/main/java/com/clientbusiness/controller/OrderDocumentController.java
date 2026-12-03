package com.clientbusiness.controller;

import com.clientbusiness.exception.ApiException;
import com.clientbusiness.model.OrderDocument;
import com.clientbusiness.model.ServiceOrder;
import com.clientbusiness.model.User;
import com.clientbusiness.repository.OrderDocumentRepository;
import com.clientbusiness.repository.ServiceOrderRepository;
import com.clientbusiness.service.AuthService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

@RestController
@RequestMapping("/api/orders/{orderId}/documents")
public class OrderDocumentController {
    private static final long MAX_FILE_BYTES = 10L * 1024 * 1024;
    private static final int MAX_FILES = 5;
    private static final Set<String> ALLOWED_EXT = Set.of("pdf","doc","docx","jpg","jpeg","png");
    private final ServiceOrderRepository orders; private final OrderDocumentRepository documents; private final AuthService auth; private final Path storage;
    public OrderDocumentController(ServiceOrderRepository orders, OrderDocumentRepository documents, AuthService auth, @Value("${app.upload.dir:uploads/order-documents}") String storageDir){
        this.orders=orders; this.documents=documents; this.auth=auth; this.storage=Paths.get(storageDir).toAbsolutePath().normalize();
    }
    private ServiceOrder authorizedOrder(Long id, String header){
        User u=auth.requireUser(header); ServiceOrder o=orders.findById(id).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Order not found."));
        if(!u.isAdmin() && !Objects.equals(o.getUserId(),u.getId())) throw new ApiException(HttpStatus.FORBIDDEN,"You cannot access documents for this order.");
        return o;
    }
    @PostMapping(consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<List<com.clientbusiness.dto.OrderDocumentDto>> upload(@PathVariable Long orderId, @RequestParam("files") List<MultipartFile> files, @RequestHeader(value="Authorization",required=false) String header){
        authorizedOrder(orderId,header);
        if(files==null || files.isEmpty()) throw new ApiException(HttpStatus.BAD_REQUEST,"Choose at least one document.");
        if(files.size()>MAX_FILES) throw new ApiException(HttpStatus.BAD_REQUEST,"Upload up to 5 documents per order.");
        try { Files.createDirectories(storage); } catch(IOException e){throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR,"Could not prepare file storage.");}
        List<OrderDocument> saved=new ArrayList<>();
        for(MultipartFile file:files){
            if(file==null || file.isEmpty()) continue; if(file.getSize()>MAX_FILE_BYTES) throw new ApiException(HttpStatus.BAD_REQUEST,"Each file must be 10 MB or smaller.");
            String original=Path.of(Objects.requireNonNullElse(file.getOriginalFilename(),"document")).getFileName().toString();
            String ext=original.contains(".")?original.substring(original.lastIndexOf('.')+1).toLowerCase(Locale.ROOT):"";
            if(!ALLOWED_EXT.contains(ext)) throw new ApiException(HttpStatus.BAD_REQUEST,"Unsupported file type. Upload PDF, DOC, DOCX, JPG, JPEG, or PNG files.");
            byte[] fileBytes;
            try { fileBytes=file.getBytes(); } catch(IOException e){throw new ApiException(HttpStatus.BAD_REQUEST,"Could not read the uploaded file.");}
            if(!matchesFileSignature(ext,fileBytes)) throw new ApiException(HttpStatus.BAD_REQUEST,"The uploaded file content does not match its file extension.");
            String stored=UUID.randomUUID().toString()+"."+ext; Path target=storage.resolve(stored).normalize();
            if(!target.startsWith(storage)) throw new ApiException(HttpStatus.BAD_REQUEST,"Invalid file path.");
            try { Files.write(target,fileBytes,StandardOpenOption.CREATE_NEW); } catch(IOException e){throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR,"File upload failed.");}
            OrderDocument d=new OrderDocument(); d.setOrderId(orderId); d.setOriginalFilename(original); d.setStoredFilename(stored); d.setContentType(contentTypeFor(ext)); d.setSizeBytes(file.getSize()); saved.add(documents.save(d));
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(saved.stream().map(com.clientbusiness.dto.OrderDocumentDto::from).toList());
    }
    private boolean matchesFileSignature(String ext, byte[] b){
        if(b.length<4) return false;
        if("pdf".equals(ext)) return b[0]=='%' && b[1]=='P' && b[2]=='D' && b[3]=='F';
        if("jpg".equals(ext)||"jpeg".equals(ext)) return (b[0]&0xff)==0xff && (b[1]&0xff)==0xd8 && (b[2]&0xff)==0xff;
        if("png".equals(ext)) return b.length>=8 && (b[0]&0xff)==0x89 && b[1]=='P' && b[2]=='N' && b[3]=='G' && b[4]==13 && b[5]==10 && b[6]==26 && b[7]==10;
        if("doc".equals(ext)) return (b[0]&0xff)==0xd0 && (b[1]&0xff)==0xcf && (b[2]&0xff)==0x11 && (b[3]&0xff)==0xe0;
        if("docx".equals(ext)) return b[0]=='P' && b[1]=='K' && b[2]==3 && b[3]==4;
        return false;
    }
    private String contentTypeFor(String ext){
        return switch(ext){case "pdf"->"application/pdf";case "doc"->"application/msword";case "docx"->"application/vnd.openxmlformats-officedocument.wordprocessingml.document";case "jpg","jpeg"->"image/jpeg";case "png"->"image/png";default->"application/octet-stream";};
    }
    @GetMapping
    public List<com.clientbusiness.dto.OrderDocumentDto> list(@PathVariable Long orderId,@RequestHeader(value="Authorization",required=false) String header){
        authorizedOrder(orderId,header); return documents.findAllByOrderIdOrderByIdAsc(orderId).stream().map(com.clientbusiness.dto.OrderDocumentDto::from).toList();
    }
    @GetMapping("/{documentId}/download")
    public ResponseEntity<byte[]> download(@PathVariable Long orderId,@PathVariable Long documentId,@RequestHeader(value="Authorization",required=false) String header){
        authorizedOrder(orderId,header); OrderDocument d=documents.findByIdAndOrderId(documentId,orderId).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Document not found."));
        Path file=storage.resolve(d.getStoredFilename()).normalize(); if(!file.startsWith(storage)||!Files.exists(file)) throw new ApiException(HttpStatus.NOT_FOUND,"Stored document is unavailable.");
        try { byte[] bytes=Files.readAllBytes(file); String safe=d.getOriginalFilename().replace("\"","_").replace("\r","_").replace("\n","_"); return ResponseEntity.ok().contentType(MediaType.parseMediaType(d.getContentType())).header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename(safe).build().toString()).header("X-Content-Type-Options","nosniff").body(bytes); } catch(IOException e){throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR,"Could not read the document.");}
    }
}
