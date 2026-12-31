package com.nowone.cms.graphql.service.impl;

import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.AttachmentLink;
import com.nowone.cm.service.AttachmentMedia;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentBoard;
import com.nowone.cms.cmm.dto.CmsContentMediaRef;
import com.nowone.cms.cmm.dto.CmsContentTaxon;
import com.nowone.cms.cmm.dto.CmsRoute;
import com.nowone.cms.graphql.service.CmsContentGqlService;
import com.nowone.cms.graphql.service.CmsWritingService;
import com.nowone.cms.service.CmsBoardService;
import com.nowone.cms.service.CmsContentBoardService;
import com.nowone.cms.service.CmsContentMediaRefService;
import com.nowone.cms.service.CmsContentService;
import com.nowone.cms.service.CmsContentTaxonService;
import com.nowone.cms.service.CmsRouteService;
import com.nowone.cms.service.CmsTaxonService;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import org.jsoup.Jsoup;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultCmsWritingService implements CmsWritingService {
    private final Optional<AttachmentMedia> files;
    private final Optional<AttachmentLink> links;
    private final CmsContentMediaRefService references;
    private final CmsBoardService cmsBoardService;
    private final CmsTaxonService cmsTaxonService;
    private final CmsContentService cmsContentService;
    private final CmsContentBoardService cmsContentBoardService;
    private final CmsContentTaxonService cmsContentTaxonService;
    private final CmsRouteService cmsRouteService;
    private final CmsContentGqlService cmsContentGqlService;
    private final CmAccessChecker gqlAmAccessChecker;

    public DefaultCmsWritingService(
            Optional<AttachmentMedia> files,
            Optional<AttachmentLink> links,
            CmsContentMediaRefService references,
            CmsBoardService cmsBoardService,
            CmsTaxonService cmsTaxonService,
            CmsContentService cmsContentService,
            CmsContentBoardService cmsContentBoardService,
            CmsContentTaxonService cmsContentTaxonService,
            CmsRouteService cmsRouteService,
            CmsContentGqlService cmsContentGqlService,
            @Qualifier("gqlAmAccessChecker") CmAccessChecker gqlAmAccessChecker) {
        this.files = files;
        this.links = links;
        this.references = references;
        this.cmsBoardService = cmsBoardService;
        this.cmsTaxonService = cmsTaxonService;
        this.cmsContentService = cmsContentService;
        this.cmsContentBoardService = cmsContentBoardService;
        this.cmsContentTaxonService = cmsContentTaxonService;
        this.cmsRouteService = cmsRouteService;
        this.cmsContentGqlService = cmsContentGqlService;
        this.gqlAmAccessChecker = gqlAmAccessChecker;
    }

    private Predicate<String> allowed(String user) {
        return operation -> gqlAmAccessChecker.check(user, "GQL:" + operation);
    }

    private static void require(boolean condition) {
        if (!condition) throw new CmException(CmErrorCode.ACCESS_DENIED);
    }

    private SearchParam active(String oid) {
        if (oid == null)
            return SearchParam.builder().addColumn("itemStatus", "ENABLED").build();
        return SearchParam.builder()
                .addColumn("itemStatus", "ENABLED")
                .addColumn("cntOid", oid)
                .build();
    }

    private List<String> categories(String oid) {
        return cmsContentTaxonService.list(active(oid)).stream()
                .map(CmsContentTaxon.DTO::getTaxonOid)
                .distinct()
                .toList();
    }

    private String primary(List<CmsContentBoard.DTO> links) {
        return links.stream()
                .filter(link -> "Y".equals(link.getPrimaryYn()))
                .map(CmsContentBoard.DTO::getBoardOid)
                .findFirst()
                .orElse(null);
    }

    private boolean boards(Predicate<String> can) {
        return can.test("CmsBoardQuery.list")
                && can.test("CmsContentBoardQuery.list")
                && can.test("CmsContentBoardMutation.connect");
    }

    private boolean taxons(Predicate<String> can) {
        return can.test("CmsTaxonQuery.list")
                && can.test("CmsContentTaxonQuery.list")
                && can.test("CmsContentTaxonMutation.connect");
    }

    @Override
    @Transactional(readOnly = true)
    public Options options(String oid, String user) {
        Predicate<String> can = allowed(user);
        boolean creating = oid == null;
        require(creating ? can.test("CmsContentMutation.add") : can.test("CmsContentQuery.get"));
        boolean save = can.test("CmsContentMutation.compose")
                && can.test(creating ? "CmsContentMutation.add" : "CmsContentMutation.edit");
        CmsContentGqlService.Publication state = !creating && can.test("CmsContentQuery.publication")
                ? cmsContentGqlService.publication(oid, user)
                : null;
        boolean writable = save
                && (creating || (state != null && List.of("DRAFT", "PUBLISHED").contains(state.cntStatus())));
        boolean board = writable
                && boards(can)
                && (creating
                        || (can.test("CmsContentBoardMutation.unlink")
                                && can.test("CmsContentBoardMutation.setPrimary")));
        boolean taxon = writable && taxons(can) && (creating || can.test("CmsContentTaxonMutation.unlink"));
        boolean free = creating || (state != null && state.event() == null);
        List<CmsContentMediaRef.DTO> refs = state == null || files.isEmpty() || state.draftRevOid() == null
                ? List.of()
                : references.listByRevision(oid, state.draftRevOid());
        boolean route = writable && can.test("CmsRouteQuery.list") && can.test("CmsRouteMutation.add");
        CmsRoute.DTO current = route && !creating ? primaryRoute(oid) : null;
        boolean versions = !creating && can.test("CmsContentQuery.history") && can.test("CmsContentQuery.revisions");
        return new Options(
                board
                        ? cmsBoardService.list(active(null)).stream()
                                .filter(boardRow ->
                                        !com.nowone.cms.cmm.util.CmsBoardPath.isStaff(boardRow.getBoardType()))
                                .map(b -> new Choice(b.getOid(), b.getBoardName(), "Y".equals(b.getDefaultYn())))
                                .toList()
                        : List.of(),
                taxon
                        ? cmsTaxonService.list(active(null)).stream()
                                .map(t -> new Choice(t.getOid(), t.getTaxonName(), false))
                                .toList()
                        : List.of(),
                board && !creating ? primary(cmsContentBoardService.list(active(oid))) : null,
                taxon && !creating ? categories(oid) : List.of(),
                writable,
                writable && free && can.test("CmsContentMutation.publishImmediately"),
                writable && free && can.test("CmsContentMutation.submitReview"),
                state != null && state.canReview(),
                !creating && can.test("CmsContentQuery.reviews"),
                versions,
                versions
                        && writable
                        && can.test("CmsContentMutation.restore")
                        && can.test("CmsContentPubEventMutation.cancel"),
                refs.stream()
                        .filter(r -> r.getFieldKey().matches("editor_(public|private)_file"))
                        .map(CmsContentMediaRef.DTO::getMediaOid)
                        .findFirst()
                        .orElse(null),
                refs.stream().anyMatch(r -> r.getFieldKey().startsWith("editor_public_")),
                route
                        && (current == null
                                || ("ENABLED".equals(current.getItemStatus()) && can.test("CmsRouteMutation.edit"))),
                current == null ? null : current.getCntPath());
    }

    private CmsRoute.DTO primaryRoute(String oid) {
        return cmsRouteService.getFirst(SearchParam.builder()
                .addColumn("cntOid", oid)
                .addColumn("cntLocale", "ko")
                .addColumn("primaryYn", "Y")
                .build());
    }

    @Override
    @Transactional
    public CmsContent.DTO compose(
            CmsContent.DTO command,
            String boardOid,
            List<String> taxonOids,
            String intent,
            boolean publicFiles,
            String path) {
        String user = command.getOwnerUserOid();
        Predicate<String> can = allowed(user);
        boolean creating = command.getOid() == null || command.getOid().isBlank();
        require(
                creating
                        ? can.test("CmsContentMutation.add")
                        : can.test("CmsContentQuery.get") && can.test("CmsContentMutation.edit"));
        boolean publish = "PUBLISH".equals(intent);
        boolean submit = "SUBMIT".equals(intent);
        require("SAVE".equals(intent)
                || (publish && can.test("CmsContentMutation.publishImmediately"))
                || (submit && can.test("CmsContentMutation.submitReview")));
        if (!creating) {
            CmsContent.DTO original = cmsContentService.getContent(command.getOid());
            require(original != null
                    && Objects.equals(original.getCntType(), command.getCntType())
                    && "ENABLED".equals(original.getItemStatus()));
        }
        boolean post = "POST".equals(command.getCntType());
        require((!publish || post) && (!submit || !post));
        java.util.Map<String, List<String>> assets = new java.util.LinkedHashMap<>();
        if ("HTML".equals(command.getBodyFormat()) && command.getCntBody() != null) {
            List<String> body = Jsoup.parseBodyFragment(command.getCntBody())
                    .select("img[data-media-oid]")
                    .eachAttr("data-media-oid")
                    .stream()
                    .distinct()
                    .toList();
            if (!body.isEmpty()) assets.put("body", body);
        }
        if (command.getOgImageMediaOid() != null
                && !command.getOgImageMediaOid().isBlank()) assets.put("cover", List.of(command.getOgImageMediaOid()));
        if (command.getAttachmentOid() != null && !command.getAttachmentOid().isBlank())
            assets.put("file", List.of(command.getAttachmentOid()));
        java.util.Set<String> pending = new java.util.TreeSet<>();
        for (java.util.Map.Entry<String, List<String>> entry : assets.entrySet()) {
            require(entry.getValue().size() <= 62 && files.isPresent());
            for (String id : entry.getValue()) {
                AttachmentMedia.File file = files.get().editor(id, user);
                require("file".equals(entry.getKey()) || file.image());
                if (file.temporary()) pending.add(id);
            }
        }
        CmsContent.DTO input = command.toBuilder()
                .attachmentOid(
                        pending.remove(command.getAttachmentOid() == null ? "" : command.getAttachmentOid())
                                ? command.getAttachmentOid()
                                : null)
                .build();
        CmsContent.DTO saved = creating ? cmsContentService.add(input) : cmsContentService.edit(input);
        for (String group : pending) links.orElseThrow().confirm(group, "CMS", saved.getOid(), user);
        for (java.util.Map.Entry<String, List<String>> entry : assets.entrySet()) {
            for (String id : entry.getValue())
                references.bindFile(
                        saved.getOid(),
                        saved.getDraftRevOid(),
                        (publicFiles ? "editor_public_" : "editor_private_") + entry.getKey(),
                        id);
        }
        String oid = saved.getOid();
        if (boardOid != null) {
            require(post && boards(can));
            com.nowone.cms.cmm.dto.CmsBoard.DTO board = cmsBoardService.get(boardOid);
            require(board != null && !com.nowone.cms.cmm.util.CmsBoardPath.isStaff(board.getBoardType()));
            List<CmsContentBoard.DTO> links = cmsContentBoardService.list(active(oid));
            String prior = primary(links);
            if (!Objects.equals(prior, boardOid)) {
                if (prior != null) {
                    require(can.test("CmsContentBoardMutation.unlink"));
                    cmsContentBoardService.unlink(oid, prior);
                }
                if (links.stream().anyMatch(link -> boardOid.equals(link.getBoardOid()))) {
                    require(can.test("CmsContentBoardMutation.setPrimary"));
                    cmsContentBoardService.setPrimary(oid, boardOid);
                } else cmsContentBoardService.connect(oid, boardOid, "Y");
            }
        }
        if (taxonOids != null) {
            require(taxons(can) && taxonOids.size() <= 128);
            List<String> prior = categories(oid);
            for (String old : prior)
                if (!taxonOids.contains(old)) {
                    require(can.test("CmsContentTaxonMutation.unlink"));
                    cmsContentTaxonService.unlink(oid, saved.getDraftRevOid(), old);
                }
            for (String id : taxonOids.stream().distinct().toList())
                if (!prior.contains(id)) cmsContentTaxonService.connect(oid, saved.getDraftRevOid(), id, 0L);
        }
        boolean automatic = path == null
                && (publish || submit)
                && can.test("CmsRouteMutation.add")
                && can.test("CmsRouteQuery.list")
                && cmsRouteService.getFirst(SearchParam.builder()
                                .addColumn("cntOid", oid)
                                .addColumn("cntLocale", "ko")
                                .build())
                        == null;
        if (path != null) {
            require(can.test("CmsRouteMutation.add") && can.test("CmsRouteQuery.list"));
            CmsRoute.DTO current = primaryRoute(oid);
            if (current != null)
                require(can.test("CmsRouteMutation.edit") && "ENABLED".equals(current.getItemStatus()));
            if (!com.nowone.cms.cmm.util.CmsRoutePath.isSitePath(path))
                throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"cntPath"});
            if (current != null && path.equals(current.getCntPath())) path = null;
        }
        // 기존 대표 경로는 활성 별칭으로 유지한다.
        if (automatic || path != null) {
            cmsRouteService.add(CmsRoute.DTO
                    .builder()
                    .cntOid(oid)
                    .cntLocale("ko")
                    .cntPath(automatic ? "/" + oid : path)
                    .primaryYn("Y")
                    .itemStatus("ENABLED")
                    .insertUser(user)
                    .updateUser(user)
                    .build());
        }
        if (!publish && !submit) return saved;
        if (submit) return cmsContentService.submitReview(oid, user);
        return cmsContentService.publishImmediately(oid, user, saved.getDraftRevOid());
    }
}
