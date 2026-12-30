package com.nowone.web.mvc.controller;

public class TreeNodeDto {
    private String id;
    private String parent;
    private String text;
    private boolean children;

    public TreeNodeDto(String id, String parent, String text, boolean children) {
        this.id = id;
        this.parent = parent;
        this.text = text;
        this.children = children;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getParent() {
        return parent;
    }

    public void setParent(String parent) {
        this.parent = parent;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public boolean isChildren() {
        return children;
    }

    public void setChildren(boolean children) {
        this.children = children;
    }

    // getter/setter 생략
}
