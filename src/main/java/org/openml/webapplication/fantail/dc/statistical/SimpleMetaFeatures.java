package org.openml.webapplication.fantail.dc.statistical;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.openml.webapplication.fantail.dc.Characterizer;

import weka.core.Attribute;
import weka.core.Instance;
import weka.core.Instances;

public class SimpleMetaFeatures extends Characterizer {

	public static final String[] ids = new String[] { "NumberOfInstances", "NumberOfFeatures", "NumberOfClasses",
			"Dimensionality", "NumberOfInstancesWithMissingValues", "NumberOfMissingValues",
			"PercentageOfInstancesWithMissingValues", "PercentageOfMissingValues", "NumberOfNumericFeatures",
			"NumberOfSymbolicFeatures", "NumberOfBinaryFeatures", "PercentageOfNumericFeatures",
			"PercentageOfSymbolicFeatures", "PercentageOfBinaryFeatures", "MajorityClassSize", "MinorityClassSize",
			"MajorityClassPercentage", "MinorityClassPercentage", "AutoCorrelation" };

	@Override
	public String[] getIDs() {
		return ids;
	}

	private Double computeAutocorrelation(Instances dataset){
		boolean anyClassUndefined = dataset.classIndex() < 0 || IntStream.range(0, dataset.numInstances())
				.mapToObj(dataset::get)
				.map(Instance::classValue).anyMatch(d -> d.isNaN());
		if (anyClassUndefined){
			return null;  // AutoCorrelation is undefined if any target value is NaN
		}

		boolean canComputeCorrelation = dataset.classAttribute().isNumeric() || dataset.classAttribute().isNominal();
		if (dataset.numInstances() == 1  || !canComputeCorrelation) {
			return 1.0;
		}
		double timeBasedChanges = 0.0;
		if (dataset.classAttribute().isNumeric()) {
			timeBasedChanges = IntStream.range(0, dataset.numInstances() - 1)
					.mapToDouble(i -> Math.abs(dataset.get(i).classValue() - dataset.get(i + 1).classValue()))
					.sum();
		} else if (dataset.classAttribute().isNominal()) {
			timeBasedChanges = IntStream.range(0, dataset.numInstances() - 1)
					.filter(i -> dataset.get(i).classValue()  != dataset.get(i+1).classValue() )
					.count();
		}
		return (dataset.numInstances() - 1 - timeBasedChanges) / (dataset.numInstances() - 1.0);

	}

	protected Map<String, Double> characterize(Instances dataset) {
		Map<String, Double> qualities = new HashMap<String, Double>();
		
		double NumberOfInstances = 0.0 + dataset.size();
		double NumberOfFeatures = 0.0 + dataset.numAttributes();
		Double Dimensionality = (NumberOfInstances > 0 ? NumberOfFeatures / NumberOfInstances : 0);

		double NumberOfInstancesWithMissingValues;
		double NumberOfMissingValues;
		Double PercentageOfInstancesWithMissingValues;
		Double PercentageOfMissingValues;
		Double PercentageOfNumericFeatures;
		Double PercentageOfSymbolicFeatures;
		Double PercentageOfBinaryFeatures;
		Double AutoCorrelation = computeAutocorrelation(dataset);

		Double NumberOfClasses;
		Double MajorityClassSize;
		Double MinorityClassSize;
		Double MajorityClassPercentage;
		Double MinorityClassPercentage;

		// Features
		double NumberOfNumericFeatures = 0.0;
		double NumberOfSymbolicFeatures = 0.0;
		double NumberOfBinaryFeatures = 0.0;
		for (int i = 0; i < dataset.numAttributes(); ++i) {
			Attribute att = dataset.attribute(i);
			if (att.isNumeric())
				NumberOfNumericFeatures++;
			if (att.isNominal()) {
				NumberOfSymbolicFeatures++;
				if (att.numValues() == 2)
					NumberOfBinaryFeatures++;
			}
		}
		PercentageOfNumericFeatures = (NumberOfFeatures > 0 ? NumberOfNumericFeatures / NumberOfFeatures * 100 : null);
		PercentageOfSymbolicFeatures = (NumberOfFeatures > 0 ? NumberOfSymbolicFeatures / NumberOfFeatures * 100 : null);
		PercentageOfBinaryFeatures = (NumberOfFeatures > 0 ? NumberOfBinaryFeatures / NumberOfFeatures * 100 : null);

		// MissingValues
		NumberOfMissingValues = 0.0;
		NumberOfInstancesWithMissingValues = 0.0;
		for (int i = 0; i < dataset.numInstances(); i++) {
			Instance currentInstance = dataset.get(i);

			for (int j = 0; j < dataset.numAttributes(); j++) {
				if (currentInstance.isMissing(j))
					NumberOfMissingValues++;
			}

			if (currentInstance.hasMissingValue())
				NumberOfInstancesWithMissingValues++;
		}
		PercentageOfInstancesWithMissingValues = (NumberOfInstances > 0 ? NumberOfInstancesWithMissingValues / NumberOfInstances * 100 : null);
		PercentageOfMissingValues = (NumberOfFeatures * NumberOfInstances > 0 ? NumberOfMissingValues / (NumberOfFeatures * NumberOfInstances) * 100 : null);

		
		// Class properties
		if (dataset.classIndex() < 0) {
			NumberOfClasses = null;
			MajorityClassSize = null;
			MinorityClassSize = null;
			MajorityClassPercentage = null;
			MinorityClassPercentage = null;
		} else if (dataset.attribute(dataset.classIndex()).type() == Attribute.NUMERIC) {
			NumberOfClasses = 0.0;
			MajorityClassSize = null;
			MinorityClassSize = null;
			MajorityClassPercentage = null;
			MinorityClassPercentage = null;
		} else {
			MajorityClassSize = Double.MIN_VALUE;
			MinorityClassSize = Double.MAX_VALUE;
			HashMap<Double, Integer> ValuesCounts = new HashMap<Double, Integer>();
			for (int i = 0; i < dataset.numInstances(); i++) {
				double value = dataset.get(i).classValue();
				if (ValuesCounts.containsKey(value)) {
					ValuesCounts.replace(value, ValuesCounts.get(value) + 1);
				} else {
					ValuesCounts.put(value, 1);
				}
			}
			for (Integer count : ValuesCounts.values()) {
				if (count > MajorityClassSize) {
					MajorityClassSize = (double) count;
				}
				if (count < MinorityClassSize) {
					MinorityClassSize = (double) count;
				}
			}
			NumberOfClasses = (double) ValuesCounts.size();
			MajorityClassPercentage = (NumberOfInstances > 0 ? MajorityClassSize / NumberOfInstances * 100 : null);
			MinorityClassPercentage = (NumberOfInstances > 0 ? MinorityClassSize / NumberOfInstances * 100 : null);
		}

		qualities.put("NumberOfInstances", NumberOfInstances);
		qualities.put("NumberOfFeatures", NumberOfFeatures);
		qualities.put("NumberOfInstancesWithMissingValues", NumberOfInstancesWithMissingValues);
		qualities.put("NumberOfMissingValues", NumberOfMissingValues);
		qualities.put("PercentageOfInstancesWithMissingValues", PercentageOfInstancesWithMissingValues);
		qualities.put("PercentageOfMissingValues", PercentageOfMissingValues);
		qualities.put("NumberOfNumericFeatures", NumberOfNumericFeatures);
		qualities.put("NumberOfSymbolicFeatures", NumberOfSymbolicFeatures);
		qualities.put("NumberOfBinaryFeatures", NumberOfBinaryFeatures);
		qualities.put("PercentageOfNumericFeatures", PercentageOfNumericFeatures);
		qualities.put("PercentageOfSymbolicFeatures", PercentageOfSymbolicFeatures);
		qualities.put("PercentageOfBinaryFeatures", PercentageOfBinaryFeatures);
		qualities.put("Dimensionality", Dimensionality);
		qualities.put("AutoCorrelation", AutoCorrelation);
		qualities.put("NumberOfClasses", NumberOfClasses);
		qualities.put("MajorityClassSize", MajorityClassSize);
		qualities.put("MinorityClassSize", MinorityClassSize);
		qualities.put("MajorityClassPercentage", MajorityClassPercentage);
		qualities.put("MinorityClassPercentage", MinorityClassPercentage);

		return qualities;
	}
}
