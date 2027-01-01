/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-05 17:31:42
 */

package com.nowone.flm.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.data.search.SortOrderType;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import com.nowone.flm.cmm.constant.FlmConst;
import com.nowone.flm.cmm.dto.FlmFile;
import com.nowone.flm.cmm.dto.FlmFileItem;
import com.nowone.flm.persistence.FlmFileItemRepository;
import com.nowone.flm.persistence.FlmFileRepository;
import com.nowone.flm.service.FlmFileService;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultFlmFileService")
public class DefaultFlmFileService extends AbstractCmService<FlmFile.DTO, String, FlmFileRepository>
        implements FlmFileService {

    protected final FlmFileItemRepository itemRepository;

    protected final EventPublisher eventPublisher;

    public DefaultFlmFileService(
            IdGenerator idGenerator,
            FlmFileRepository flmFileRepository,
            FlmFileItemRepository itemRepository,
            EventPublisher eventPublisher) {
        super(idGenerator, flmFileRepository);

        this.itemRepository = itemRepository;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public FlmFile.DTO add(FlmFile.DTO dto) {

        /*
        if(StringCheck.isEmpty(dto.getOid(), true)) {
            dto = dto.toBuilder().oid(newOid()).build();
        }
        */

        FlmFile.DTO savedDTO = super.add(dto);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new FlmFile.Event(FlmFile.Event.ADD, savedDTO, dto));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public FlmFile.DTO edit(FlmFile.DTO dto) {
        FlmFile.DTO preDTO = get(dto.getOid());

        FlmFile.DTO savedDTO = super.edit(dto);

        // 이벤트 발행
        if (eventPublisher != null) {

            eventPublisher.publish(new FlmFile.Event(FlmFile.Event.EDIT, savedDTO, preDTO));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public FlmFile.DTO remove(FlmFile.DTO dto) {
        FlmFile.DTO beforeDTO = get(dto.getOid());

        if (beforeDTO == null) {
            return null;
        }

        FlmFile.DTO removedDTO = super.remove(dto);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new FlmFile.Event(FlmFile.Event.REMOVE, removedDTO, beforeDTO));
        }

        return removedDTO;
    }

    /**
     * 같은 folder 에 같은 이름을 가진 파일
     * @param folderOid
     * @param fileName
     * @return
     */
    protected FlmFile.DTO getSameName(String folderOid, String fileName) {

        SearchParam sp = SearchParam.builder()
                .addColumn("folderOid", folderOid)
                .addColumn("fileName", fileName)
                .build();

        return this.getFirst(sp);
    }

    /**
     * 같은 folder 에 같은 이름을 가진 파일
     * @param folderOid
     * @param fileName
     * @return
     */
    protected Set<String> getSameNameSet(String folderOid, String fileName) {

        int dotIndex = fileName.lastIndexOf('.');

        String baseName = dotIndex > 0 ? fileName.substring(0, dotIndex) : fileName;

        SearchParam sp = SearchParam.builder()
                .addColumn("folderOid", folderOid)
                .addColumn("fileName", baseName, OpType.LIKE_LAST)
                .build();

        List<FlmFile.DTO> list = this.list(sp);

        Set<String> nameSet = new HashSet<>();
        for (FlmFile.DTO dto : list) {
            nameSet.add(dto.getFileName());
        }

        return nameSet;
    }

    /**
     * 새로운 이름이 있는지 검사하여 최종이름을 돌려준다.
     * @param folderOid
     * @param fileName
     * @return
     */
    protected String resolveFileName(String folderOid, String fileName) {
        Set<String> nameSet = getSameNameSet(folderOid, fileName);

        if (nameSet == null || nameSet.isEmpty()) {
            return fileName;
        }

        int dotIndex = fileName.lastIndexOf('.');

        String baseName = dotIndex > 0 ? fileName.substring(0, dotIndex) : fileName;

        String extension = dotIndex > 0 ? fileName.substring(dotIndex) : "";

        int index = 1;

        while (true) {
            String candidate = baseName + " (" + index + ")" + extension;

            if (!nameSet.contains(candidate)) {
                return candidate;
            }

            index++;
        }
    }

    /**
     * 기존 File을 제외하고 File Name 충돌 여부를 확인하여
     * 사용할 수 있는 이름을 반환한다.
     */
    protected String resolveFileName(FlmFile.DTO fileDTO, String fileName) {

        if (fileDTO.getFileName().equals(fileName)) {
            return fileName;
        }

        FlmFile.DTO sameNameFile = getSameName(fileDTO.getFolderOid(), fileName);

        if (sameNameFile == null || sameNameFile.getOid().equals(fileDTO.getOid())) {
            return fileName;
        }

        return resolveFileName(fileDTO.getFolderOid(), fileName);
    }

    /**
     * 동일 Source에서 생성된 FileItem을 조회한다.
     *
     * sourceId는 Connector까지 포함한 전역 Source ID를 사용한다.
     * 예: CONN_0000000001:docs/manual.pdf
     */
    protected FlmFileItem.DTO getSameItem(FlmFileItem.DTO itemDTO) {
        if (StringCheck.isEmpty(itemDTO.getSourceId())) {
            return null;
        }

        SearchParam sp = SearchParam.builder()
                .addColumn("sourceId", itemDTO.getSourceId())
                .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
                .build();

        return itemRepository.getFirst(sp);
    }

    /**
     * 두 FileItem의 Content Hash가 동일한지 확인한다.
     *
     * <p>
     * Hash가 없으면 동일 Content라고 판단하지 않는다.
     * Hash가 존재하고 값이 동일한 경우에만 동일 Content로 판단한다.
     * </p>
     */
    protected boolean isSameHash(FlmFileItem.DTO currentItemDTO, FlmFileItem.DTO itemDTO) {

        if (currentItemDTO == null || itemDTO == null) {
            return false;
        }

        String currentHash = currentItemDTO.getFileHash();

        String newHash = itemDTO.getFileHash();

        if (StringCheck.isEmpty(currentHash) || StringCheck.isEmpty(newHash)) {
            return false;
        }

        return currentHash.equals(newHash);
    }

    /**
     * 동일 Source이고 Content Hash까지 동일한 경우 처리한다.
     *
     * <p>
     * Content 자체는 변경되지 않았으므로:
     * </p>
     *
     * <pre>
     * - 새로운 FileItem Version을 만들지 않는다.
     * - versionNo를 증가시키지 않는다.
     * - parseStatus를 READY로 변경하지 않는다.
     * - Block / Chunk 재생성이 발생하지 않는다.
     * - Connector metadata만 갱신한다.
     * </pre>
     */
    protected FlmFile.DTO updateSameFileItem(
            FlmFile.DTO fileDTO, FlmFileItem.DTO currentItemDTO, FlmFileItem.DTO itemDTO) {

        /*
         * Source에서 이름만 변경됐을 수도 있으므로
         * 현재 Folder에서 사용할 최종 이름을 결정한다.
         */
        String fileName = resolveFileName(fileDTO, itemDTO.getItemName());

        FlmFileItem.DTO updateItemDTO = currentItemDTO.toBuilder()
                .itemName(itemDTO.getItemName())
                .sourceUri(itemDTO.getSourceUri())
                .sourceVersion(itemDTO.getSourceVersion())
                .sourceModifiedTime(itemDTO.getSourceModifiedTime())
                .build();

        FlmFileItem.DTO savedItemDTO = itemRepository.edit(updateItemDTO);

        /*
         * File 이름이나 기타 File metadata가 변경되었다면
         * FlmFile도 갱신한다.
         */
        FlmFile.DTO updateFileDTO = fileDTO.toBuilder()
                .fileName(fileName)
                .currentItemOid(savedItemDTO.getOid())
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();

        return repository.edit(updateFileDTO);
    }

    @Override
    @Transactional
    public FlmFile.DTO saveFile(String folderOid, FlmFileItem.DTO itemDTO, boolean isParsing) {

        String scanStatus = FlmConst.ScanStatus.forUpload(itemDTO.getScanStatus());
        FlmFile.DTO savedFileDTO = null;
        FlmFileItem.DTO currentItemDTO = null;

        /*
         * 1. 명시적으로 fileOid가 전달된 경우 기존 File을 우선 사용한다.
         */
        if (!StringCheck.isEmpty(itemDTO.getFileOid())) {
            savedFileDTO = get(itemDTO.getFileOid());
        }

        /*
         * 2. fileOid가 없으면 동일 Source를 찾는다.
         *
         * 동일 sourceId라면 같은 원본 파일이 다시 동기화된 것이므로
         * 기존 FlmFile의 새로운 Version으로 저장한다.
         */
        if (savedFileDTO == null) {
            FlmFileItem.DTO sameSourceItem = getSameItem(itemDTO);

            if (sameSourceItem != null) {
                savedFileDTO = get(sameSourceItem.getFileOid());
            }
        }

        //  기존 File이 존재하면 현재 FileItem을 조회한다.
        if (savedFileDTO != null && !StringCheck.isEmpty(savedFileDTO.getCurrentItemOid())) {
            currentItemDTO = itemRepository.get(savedFileDTO.getCurrentItemOid());
        }

        /*
         * 동일 Content 여부 확인.
         * Hash가 동일하면 Content는 변경되지 않은 것이다.
         * 새로운 Version을 만들지 않고기존 FileItem metadata만 수정한다.
         */
        if (currentItemDTO != null && isSameHash(currentItemDTO, itemDTO)) {
            return updateSameFileItem(savedFileDTO, currentItemDTO, itemDTO);
        }

        String fileOid;
        String fileName = itemDTO.getItemName();
        int currentVersionNo;
        if (savedFileDTO == null) {
            /*
             * 새로운 Source.
             *
             * 같은 Folder에 같은 이름의 파일이 있으면
             * 기존 File을 덮어쓰지 않고 새로운 이름을 만든다.
             */

            fileName = resolveFileName(folderOid, fileName);
            fileOid = newOid();
            currentVersionNo = 1;

        } else {
            // 기존 Source이면 기존 FlmFile 유지.

            fileOid = savedFileDTO.getOid();
            currentVersionNo = savedFileDTO.getCurrentVersionNo() + 1;

            /*
             * Source에서 파일명이 변경되었을 수 있다.
             *
             * 같은 Folder에 동일 이름의 다른 File이 존재하면
             * 충돌하지 않는 이름으로 변경한다.
             */
            if (!savedFileDTO.getFileName().equals(fileName)) {
                FlmFile.DTO sameNameFile = getSameName(savedFileDTO.getFolderOid(), fileName);

                if (sameNameFile != null && !sameNameFile.getOid().equals(fileOid)) {
                    fileName = resolveFileName(savedFileDTO.getFolderOid(), fileName);
                }
            }
        }

        FlmFileItem.DTO.DTOBuilder<?, ?> builder = itemDTO.toBuilder()
                .fileOid(fileOid)
                .parseStatus(isParsing ? FlmConst.ParseStatus.READY : FlmConst.ParseStatus.SKIPPED)
                .scanStatus(scanStatus)
                .versionNo(currentVersionNo);

        if (StringCheck.isEmpty(itemDTO.getOid())) {
            builder.oid(newOid()).storageType(FlmConst.StorageType.LOCAL).uploadStatus(FlmConst.UploadStatus.READY);
        }

        FlmFileItem.DTO newItemDTO = builder.build();

        FlmFileItem.DTO savedItemDTO = itemRepository.add(newItemDTO);

        // 이벤트 발행
        if (eventPublisher != null) {
            Map<String, Object> data = Map.of("isParsing", isParsing);
            eventPublisher.publish(new FlmFileItem.Event(FlmFileItem.Event.ADD, savedItemDTO, itemDTO, data));
        }

        if (savedFileDTO == null) {
            FlmFile.DTO fileDTO = FlmFile.DTO
                    .builder()
                    .oid(fileOid)
                    .compOid(itemDTO.getCompOid())
                    .folderOid(folderOid)
                    .fileName(fileName)
                    .thumbnailPath(itemDTO.getThumbnailPath())
                    .fileType(FlmConst.FileType.FILE)
                    .contentType(itemDTO.getContentType())
                    .currentItemOid(savedItemDTO.getOid())
                    .lockYn(CmConst.YES)
                    .fileStatus(FlmConst.FileStatus.ACTIVE)
                    .currentVersionNo(currentVersionNo)
                    .fileSize(itemDTO.getFileSize())
                    .itemStatus(CmConst.ItemStatus.ENABLED)
                    .build();

            savedFileDTO = repository.add(fileDTO);

        } else {
            // 이전 항목은 고정 버전과 시점 조회가 계속 사용한다.
            FlmFile.DTO fileDTO = savedFileDTO.toBuilder()
                    .fileName(fileName)
                    .contentType(itemDTO.getContentType())
                    .currentItemOid(savedItemDTO.getOid())
                    .currentVersionNo(currentVersionNo)
                    .fileSize(itemDTO.getFileSize())
                    .itemStatus(CmConst.ItemStatus.ENABLED)
                    .thumbnailPath(itemDTO.getThumbnailPath())
                    .build();

            savedFileDTO = repository.edit(fileDTO);
        }

        return savedFileDTO;
    }

    @Override
    @Transactional(readOnly = true)
    public FlmFileItem.DTO revision(String fileOid, Integer version, Long at) {
        if (fileOid == null
                || fileOid.isBlank()
                || (version == null) == (at == null)
                || version != null && version < 1
                || at != null && at < 1) return null;
        FlmFile.DTO file = get(fileOid);
        if (file == null
                || !CmConst.ItemStatus.ENABLED.equals(file.getItemStatus())
                || !FlmConst.FileStatus.ACTIVE.equals(file.getFileStatus())) return null;
        SearchParam.Builder query = SearchParam.builder().isOr(false).addColumn("fileOid", fileOid);
        if (version != null) query.addColumn("versionNo", version);
        else
            query.addColumn("insertTime", at, OpType.LE)
                    .addSort("insertTime", SortOrderType.DESC)
                    .addSort("versionNo", SortOrderType.DESC);
        //  해당 버전이 차단됐으면 이전 버전으로 우회하지 않는다.
        FlmFileItem.DTO item = itemRepository.getFirst(query.build());
        if (item == null
                || !fileOid.equals(item.getFileOid())
                || !CmConst.ItemStatus.ENABLED.equals(item.getItemStatus())
                || item.getVersionNo() == null
                || item.getVersionNo() < 1
                || version != null && !version.equals(item.getVersionNo())
                || at != null
                        && (item.getInsertTime() == null || item.getInsertTime() <= 0 || item.getInsertTime() > at))
            return null;
        return item;
    }

    @Override
    @Transactional
    public int changeFolder(String type, String folderOid, List<String> fileIdList) {

        if (folderOid == null) {
            return 0;
        }

        if (fileIdList == null || fileIdList.isEmpty()) {
            return 0;
        }

        if ("move".equals(type)) {
            for (String oid : fileIdList) {
                FlmFile.DTO dto = this.get(oid);

                if (dto == null || folderOid.equals(dto.getFolderOid())) {
                    continue;
                }

                FlmFile.DTO folderFileDTO = getSameName(folderOid, dto.getFileName());

                if (folderFileDTO != null) {
                    FlmFileItem.DTO itemDTO = dto.getItem();
                    itemDTO = itemDTO.toBuilder().oid(null).fileOid(null).build();

                    saveFile(folderOid, itemDTO, false);

                    remove(dto);

                } else {
                    // 이동할 폴더에 똑같은 이름이 없으면

                    dto = dto.toBuilder().folderOid(folderOid).build();
                    this.edit(dto);
                }

                // 똑같은 이름이 있으면
            }
        } else {
            // 복사면
            for (String oid : fileIdList) {
                FlmFile.DTO dto = this.get(oid);

                if (dto == null || folderOid.equals(dto.getFolderOid())) {
                    continue;
                }

                FlmFileItem.DTO itemDTO = dto.getItem();

                itemDTO = itemDTO.toBuilder()
                        .oid(null)
                        .fileOid(null)
                        .sourceId(null)
                        .build();

                saveFile(folderOid, itemDTO, false);
            }
        }

        return fileIdList.size();
    }
}
