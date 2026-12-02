package com.salesmanager.shop.model.shipping;

import java.io.Serializable;

public class BoxConfiguration implements Serializable {
	
	private static final long serialVersionUID = 1L;

	private String code;
	
	private double boxWidth = 0;
	private double boxHeight = 0;
	private double boxLength = 0;
	private double boxWeight = 0;
	private double maxWeight = 0;

	public String getCode() {
		return code;
	}

	public void setCode(String code) {
		this.code = code;
	}

	public double getBoxWidth() {
		return boxWidth;
	}

	public void setBoxWidth(double boxWidth) {
		this.boxWidth = boxWidth;
	}

	public double getBoxHeight() {
		return boxHeight;
	}

	public void setBoxHeight(double boxHeight) {
		this.boxHeight = boxHeight;
	}

	public double getBoxLength() {
		return boxLength;
	}

	public void setBoxLength(double boxLength) {
		this.boxLength = boxLength;
	}

	public double getBoxWeight() {
		return boxWeight;
	}

	public void setBoxWeight(double boxWeight) {
		this.boxWeight = boxWeight;
	}

	public double getMaxWeight() {
		return maxWeight;
	}

	public void setMaxWeight(double maxWeight) {
		this.maxWeight = maxWeight;
	}

}
