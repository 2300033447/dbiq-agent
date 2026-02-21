package com.dbiq.agents.service;

import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.select.Select;
import net.sf.jsqlparser.util.TablesNamesFinder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class SqlParserService {

    public ParsedSqlInfo parseSql(String sql) {
        ParsedSqlInfo info = new ParsedSqlInfo();
        info.setOriginalSql(sql);

        try {
            Statement statement = CCJSqlParserUtil.parse(sql);
            info.setSyntaxValid(true);
            info.setParsedStatement(statement);

            // Extract table names
            TablesNamesFinder tablesNamesFinder = new TablesNamesFinder();
            List<String> tableList = tablesNamesFinder.getTableList(statement);
            info.setTables(tableList != null ? tableList : new ArrayList<>());

            // We can add logic to detect cross joins, select *, etc. directly from the AST.
            // For now, setting the basic AST structure.
            
            if (statement instanceof Select) {
                String statementStr = statement.toString().toUpperCase();
                if (statementStr.contains("CROSS JOIN")) {
                    info.getRiskFlags().add("CROSS_JOIN");
                }
            }

        } catch (JSQLParserException e) {
            info.setSyntaxValid(false);
            info.setSyntaxError(e.getMessage());
        }

        return info;
    }

    public static class ParsedSqlInfo {
        private String originalSql;
        private boolean isSyntaxValid;
        private String syntaxError;
        private Statement parsedStatement;
        private List<String> tables = new ArrayList<>();
        private List<String> riskFlags = new ArrayList<>();

        // Getters and Setters
        public String getOriginalSql() { return originalSql; }
        public void setOriginalSql(String originalSql) { this.originalSql = originalSql; }
        public boolean isSyntaxValid() { return isSyntaxValid; }
        public void setSyntaxValid(boolean syntaxValid) { isSyntaxValid = syntaxValid; }
        public String getSyntaxError() { return syntaxError; }
        public void setSyntaxError(String syntaxError) { this.syntaxError = syntaxError; }
        public Statement getParsedStatement() { return parsedStatement; }
        public void setParsedStatement(Statement parsedStatement) { this.parsedStatement = parsedStatement; }
        public List<String> getTables() { return tables; }
        public void setTables(List<String> tables) { this.tables = tables; }
        public List<String> getRiskFlags() { return riskFlags; }
        public void setRiskFlags(List<String> riskFlags) { this.riskFlags = riskFlags; }
    }
}
