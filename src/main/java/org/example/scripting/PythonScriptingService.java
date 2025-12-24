package org.example.scripting;

import org.example.model.CpvCode;
import org.example.model.DataModel;
import org.example.model.ProcurementItem;
import org.python.core.PyObject;
import org.python.core.PyString;
import org.python.util.PythonInterpreter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.StringWriter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PythonScriptingService {
    private static final Logger logger = LoggerFactory.getLogger(PythonScriptingService.class);

    private PythonInterpreter interpreter;
    private DataModel dataModel;
    private StringWriter outputWriter;
    private boolean isInitialized = false;

    public PythonScriptingService(DataModel dataModel) {
        this.dataModel = dataModel;
        this.outputWriter = new StringWriter();
        initializeInterpreter();
    }

    private void initializeInterpreter() {
        try {
            interpreter = new PythonInterpreter();

            interpreter.setOut(outputWriter);
            interpreter.setErr(outputWriter);

            interpreter.exec("import sys");
            interpreter.exec("import math");
            interpreter.exec("import re");
            interpreter.exec("import json");
            interpreter.exec("import datetime");

            updateDataModel(dataModel);

            isInitialized = true;
            logger.info("Python interpreter initialized successfully");
        } catch (Exception e) {
            logger.error("Error initializing Python interpreter: {}", e.getMessage(), e);
            isInitialized = false;
        }
    }

    public void updateDataModel(DataModel dataModel) {
        this.dataModel = dataModel;

        if (dataModel == null || interpreter == null) {
            logger.warn("Cannot update data model: dataModel is null or interpreter not initialized");
            return;
        }

        try {
            interpreter.exec("if 'procurement_items' in globals(): del procurement_items");
            interpreter.exec("if 'cpv_codes' in globals(): del cpv_codes");

            interpreter.exec("procurement_items = []");
            interpreter.exec("cpv_codes = {}");

            List<ProcurementItem> items = dataModel.getProcurementItems();
            for (int i = 0; i < items.size(); i++) {
                ProcurementItem item = items.get(i);

                StringBuilder itemCode = new StringBuilder();
                itemCode.append("item = {}\n");
                itemCode.append("item['objectName'] = ").append(pythonStr(item.getObjectName())).append("\n");
                itemCode.append("item['rowNumber'] = ").append(item.getRowNumber()).append("\n");
                itemCode.append("item['valueWithoutTVA'] = ").append(item.getValueWithoutTVA()).append("\n");
                itemCode.append("item['valueWithTVA'] = ").append(item.getValueWithTVA()).append("\n");

                itemCode.append("item['cpvCodes'] = [");
                for (String code : item.getCpvCodes()) {
                    itemCode.append(pythonStr(code)).append(", ");
                }
                itemCode.append("]\n");

                itemCode.append("item['cpvField'] = ").append(pythonStr(item.getCpvField())).append("\n");
                itemCode.append("item['source'] = ").append(pythonStr(item.getSource())).append("\n");
                itemCode.append("item['initiationDate'] = ").append(pythonStr(item.getInitiationDate())).append("\n");
                itemCode.append("item['completionDate'] = ").append(pythonStr(item.getCompletionDate())).append("\n");

                itemCode.append("procurement_items.append(item)\n");

                interpreter.exec(itemCode.toString());
            }

            Map<String, CpvCode> cpvMap = dataModel.getCpvCodeMap();
            for (Map.Entry<String, CpvCode> entry : cpvMap.entrySet()) {
                String code = entry.getKey();
                CpvCode cpvCode = entry.getValue();

                StringBuilder cpvCodeBuilder = new StringBuilder();
                cpvCodeBuilder.append("cpv_codes[").append(pythonStr(code)).append("] = {");
                cpvCodeBuilder.append("'code': ").append(pythonStr(cpvCode.getCode())).append(", ");
                cpvCodeBuilder.append("'romanianName': ").append(pythonStr(cpvCode.getRomanianName())).append(", ");
                cpvCodeBuilder.append("'englishName': ").append(pythonStr(cpvCode.getEnglishName()));
                cpvCodeBuilder.append("}");

                interpreter.exec(cpvCodeBuilder.toString());
            }

            setupHelperFunctions();

            logger.info("Data model updated in Python interpreter: {} items, {} CPV codes",
                    items.size(), cpvMap.size());
        } catch (Exception e) {
            logger.error("Error updating data model in Python interpreter: {}", e.getMessage(), e);
        }
    }

    private void setupHelperFunctions() {
        String helperCode = """
        def get_items_by_cpv(cpv_prefix):
            '''Get all items matching a CPV code prefix'''
            if 'procurement_items' not in globals():
                return []
            result = []
            for item in procurement_items:
                for code in item.get('cpvCodes', []):
                    if code.startswith(cpv_prefix):
                        result.append(item)
                        break
            return result
        
        def get_total_value(items=None):
            '''Calculate total value of items'''
            if items is None:
                if 'procurement_items' not in globals():
                    return 0
                items = procurement_items
            total = 0
            for item in items:
                total += item.get('valueWithoutTVA', 0)
            return total
        
        def get_category_name(category_code):
            '''Get the human-readable name for a category code'''
            if 'cpv_codes' not in globals():
                return "Category " + str(category_code)
                
            for code, details in cpv_codes.items():
                if code.startswith(category_code):
                    return details.get('romanianName', "Category " + str(category_code))
            return "Category " + str(category_code)
        
        def group_by_category(items=None):
            '''Group items by CPV category (first 2 digits)'''
            if items is None:
                if 'procurement_items' not in globals():
                    return {}
                items = procurement_items
            
            result = {}
            for item in items:
                category = None
                for cpv_code in item.get('cpvCodes', []):
                    if len(cpv_code) >= 2:
                        category = cpv_code[:2]
                        break
                
                if category:
                    if category not in result:
                        result[category] = []
                    result[category].append(item)
                elif '00' not in result:
                    result['00'] = []
                    result['00'].append(item)
                else:
                    result['00'].append(item)
            
            return result
        
        def format_currency(value):
            '''Format a value as RON currency'''
            return "%.2f RON" % value
        
        def extract_month(date_str):
            '''Extract month from a date string'''
            if not date_str:
                return None
            
            date_str = date_str.lower()
            
            # Romanian month names
            if 'ian' in date_str or 'ianuarie' in date_str:
                return 'Jan'
            elif 'feb' in date_str or 'februarie' in date_str:
                return 'Feb'
            elif 'mar' in date_str or 'martie' in date_str:
                return 'Mar'
            elif 'apr' in date_str or 'aprilie' in date_str:
                return 'Apr'
            elif 'mai' in date_str:
                return 'May'
            elif 'iun' in date_str or 'iunie' in date_str:
                return 'Jun'
            elif 'iul' in date_str or 'iulie' in date_str:
                return 'Jul'
            elif 'aug' in date_str or 'august' in date_str:
                return 'Aug'
            elif 'sep' in date_str or 'septembrie' in date_str:
                return 'Sep'
            elif 'oct' in date_str or 'octombrie' in date_str:
                return 'Oct'
            elif 'noi' in date_str or 'noiembrie' in date_str:
                return 'Nov'
            elif 'dec' in date_str or 'decembrie' in date_str:
                return 'Dec'
            
            # English month names
            months = {
                'jan': 'Jan', 'feb': 'Feb', 'mar': 'Mar',
                'apr': 'Apr', 'may': 'May', 'jun': 'Jun',
                'jul': 'Jul', 'aug': 'Aug', 'sep': 'Sep',
                'oct': 'Oct', 'nov': 'Nov', 'dec': 'Dec'
            }
            
            for abbr, month in months.items():
                if abbr in date_str:
                    return month
            
            return None
        """;

        interpreter.exec(helperCode);
    }

    public String executeScript(String script) {
        if (!isInitialized) {
            return "Error: Python interpreter is not properly initialized.";
        }

        if (dataModel == null || dataModel.getProcurementItems().isEmpty()) {
            return "Warning: No data loaded. Script execution may not provide meaningful results.";
        }

        outputWriter.getBuffer().setLength(0);

        try {
            setupHelperFunctions();

            interpreter.exec(script);
            String output = outputWriter.toString();

            if (output.trim().isEmpty()) {
                return "Script executed successfully, but produced no output.";
            }

            return output;
        } catch (Exception e) {
            logger.error("Error executing Python script: {}", e.getMessage(), e);
            return "Error executing script: " + e.getMessage();
        }
    }

    private String fixFStringSyntax(String script) {
        return script;
    }

    private String pythonStr(String str) {
        if (str == null) {
            return "''";
        }

        String escaped = str.replace("\\", "\\\\")
                .replace("'", "\\'")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");

        return "'" + escaped + "'";
    }
}