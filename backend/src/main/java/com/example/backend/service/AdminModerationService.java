package com.example.backend.service;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.example.backend.dto.admin.ModerationReportRequest;
import com.example.backend.dto.admin.ModerationTermRequest;
import com.example.backend.dto.admin.ModerationUpdateRequest;
import com.example.backend.entity.ModerationReport;
import com.example.backend.entity.ModerationTerm;
import com.example.backend.entity.ModerationAction;
import com.example.backend.entity.UserStatus;
import com.example.backend.repository.ModerationReportRepository;
import com.example.backend.repository.ModerationTermRepository;
import com.example.backend.repository.ModerationActionRepository;
import com.example.backend.repository.UserRepository;

@Service
public class AdminModerationService {
	private final ModerationReportRepository reports;
	private final ModerationTermRepository terms;
	private final UserRepository users;
	private final ModerationActionRepository actions;
	public AdminModerationService(ModerationReportRepository reports, ModerationTermRepository terms, UserRepository users, ModerationActionRepository actions) { this.reports=reports; this.terms=terms; this.users=users; this.actions=actions; }
	@Transactional(readOnly=true) public List<ModerationReport> list(String type,String status,String severity) {
		return reports.findAll(Sort.by(Sort.Direction.DESC,"updatedAt")).stream()
			.filter(r -> type==null || type.isBlank() || r.getContentType().equals(type))
			.filter(r -> status==null || status.isBlank() || r.getStatus().equals(status))
			.filter(r -> severity==null || severity.isBlank() || r.getSeverity().equals(severity)).toList();
	}
	@Transactional public ModerationReport create(ModerationReportRequest req,String admin) {
		ModerationReport report=new ModerationReport();
		String rule = terms.findAllByOrderByKindAscValueAsc().stream().filter(t -> t.getKind().equals("RULE"))
			.map(ModerationTerm::getValue).filter(word -> req.contentBody().toLowerCase(java.util.Locale.ROOT).contains(word.toLowerCase(java.util.Locale.ROOT))).findFirst().orElse(null);
		String severity = req.severity();
		String reason = req.reason();
        if (rule != null) { if (severity.equals("LOW") || severity.equals("MEDIUM")) severity="HIGH"; reason = (reason + " [Regle detectee: " + rule + "]"); if (reason.length() > 500) reason = reason.substring(0,500); }
		report.create(req.contentType(),req.contentTitle(),req.contentBody(),req.contentAuthor(),reason,req.category(),severity,admin);
		ModerationReport saved=reports.save(report); log(saved,admin,"CREATED","Signalement créé"); return saved;
	}
	@Transactional public ModerationReport update(long id,ModerationUpdateRequest req,String admin) {
		ModerationReport r=get(id);
		r.update(req.severity(),req.status(),req.visibility(),req.assignedTo(),req.internalNote(),req.decision());
		log(r,admin,"UPDATED",String.join("; ",java.util.stream.Stream.of(req.severity()==null?null:"gravité="+req.severity(),req.status()==null?null:"statut="+req.status(),req.visibility()==null?null:"visibilité="+req.visibility(),req.assignedTo()==null?null:"assigné à="+req.assignedTo(),req.internalNote()==null?null:"note ajoutée",req.decision()==null?null:"décision="+req.decision()).filter(java.util.Objects::nonNull).toList()));
		return r;
	}
	@Transactional(readOnly=true) public List<ModerationAction> history(long id){get(id);return actions.findAllByReportIdOrderByOccurredAtDesc(id);}
	@Transactional(readOnly=true) public ModerationReport get(long id) { return reports.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Signalement introuvable.")); }
	@Transactional public void delete(long id,String admin) { ModerationReport r=get(id); log(r,admin,"DELETED","Signalement supprimé"); reports.delete(r); }
	@Transactional public void cleanClosed() { for (ModerationReport r : reports.findAll()) if (!r.getStatus().equals("PENDING")) { actions.deleteAllByReportId(r.getId()); reports.delete(r); } }
	@Transactional(readOnly=true) public List<ModerationTerm> terms() { return terms.findAllByOrderByKindAscValueAsc(); }
	@Transactional public ModerationTerm createTerm(ModerationTermRequest req) { return terms.save(new ModerationTerm(req.kind(),req.value(),req.description())); }
	@Transactional public void deleteTerm(long id) { if(!terms.existsById(id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND); terms.deleteById(id); }
	@Transactional(readOnly=true) public Map<String,Object> stats() {
		List<ModerationReport> all=reports.findAll();
		return Map.of("total",all.size(),"pending",all.stream().filter(r->r.getStatus().equals("PENDING")).count(),
			"byType",all.stream().collect(Collectors.groupingBy(ModerationReport::getContentType,Collectors.counting())),
			"byMonth",all.stream().collect(Collectors.groupingBy(r->r.getCreatedAt().toString().substring(0,7),Collectors.counting())));
	}
	@Transactional public void sanction(long id,String type,String admin) {
		ModerationReport r=get(id);
		if(type.equals("SUSPEND") && r.getContentAuthor()!=null) users.findByEmail(r.getContentAuthor()).ifPresent(user->{user.setStatus(UserStatus.SUSPENDED); user.revokeSessions();});
		else if(!type.equals("WARN")) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Sanction invalide.");
		r.update(null,null,null,null,null,type.equals("WARN")?"AVERTISSEMENT":"SUSPENSION");
		log(r,admin,"SANCTION",type);
	}
	private void log(ModerationReport report,String admin,String action,String details){actions.save(new ModerationAction(report.getId(),admin,action,details));}
	public byte[] exportCsv() {
		String csv="id,type,titre,auteur,raison,categorie,gravite,statut,visibilite,admin,cree_le\r\n"+list(null,null,null).stream().map(r->List.of(String.valueOf(r.getId()),r.getContentType(),r.getContentTitle(),safe(r.getContentAuthor()),r.getReason(),r.getCategory(),r.getSeverity(),r.getStatus(),r.getVisibility(),r.getReportedBy(),r.getCreatedAt().toString()).stream().map(this::cell).collect(Collectors.joining(","))).collect(Collectors.joining("\r\n"));
		return ("\uFEFF"+csv).getBytes(StandardCharsets.UTF_8);
	}
	private String safe(String s){return s==null?"":s;}
	private String cell(String s){String v=s==null?"":s; if(!v.stripLeading().isEmpty() && "=+-@\t\r".indexOf(v.stripLeading().charAt(0))>=0)v="'"+v; return "\""+v.replace("\"","\"\"")+"\"";}
}
