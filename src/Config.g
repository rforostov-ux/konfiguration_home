header {
package variant26;

import antlr.TokenStreamRecognitionException;
import java.io.StringReader;
import java.util.StringJoiner;
}

class ConfigParser extends Parser;

options {
    defaultErrorHandler = false;
}

{
    static String translate(String source) {
        ConfigLexer lexer = new ConfigLexer(new StringReader(source));
        ConfigParser parser = new ConfigParser(lexer);
        ConfigCompiler compiler = new ConfigCompiler();
        try {
            return parser.document(compiler);
        } catch (TokenStreamRecognitionException error) {
            throw ConfigException.lexical(error.recog.getLine(), error.recog.getColumn());
        } catch (RecognitionException error) {
            throw ConfigException.syntax(error.getLine(), error.getColumn(), error.getMessage());
        } catch (TokenStreamException error) {
            throw ConfigException.input(error.getMessage());
        }
    }
}

document[ConfigCompiler compiler] returns [String result]
    { StringBuilder toml = new StringBuilder(); int index = 0; String output; }
    : (declaration[compiler])*
      (output=value[compiler] { toml.append(compiler.toToml(output, index++)); })*
      EOF
      { result = toml.toString(); }
    ;

declaration[ConfigCompiler compiler] { String constant; }
    : name:NAME ASSIGN constant=value[compiler] SEMICOLON
      { compiler.define(name.getText(), constant, name.getLine(), name.getColumn()); }
    ;

value[ConfigCompiler compiler] returns [String result]
    : number:NUMBER {
          result = compiler.formatNumber(number.getText(), number.getLine(), number.getColumn());
      }
    | string:STRING {
          String literal = string.getText();
          result = compiler.quote(literal.substring(1, literal.length() - 1));
      }
    | result=array[compiler]
    | CARET LPAREN name:NAME RPAREN {
          result = compiler.resolve(name.getText(), name.getLine(), name.getColumn());
      }
    ;

array[ConfigCompiler compiler] returns [String result]
    { StringJoiner values = new StringJoiner(", ", "[", "]"); String element; }
    : LPAREN LBRACE
      (element=value[compiler] { values.add(element); }
        (COMMA element=value[compiler] { values.add(element); })*
      )?
      RBRACE RPAREN
      { result = values.toString(); }
    ;

class ConfigLexer extends Lexer;

options {
    k = 2;
    charVocabulary = '\u0000'..'\uFFFE';
}

NAME : ('a'..'z') ('a'..'z' | '0'..'9' | '_')* ;
NUMBER : ('0'..'9')+ ;
STRING : '\'' ('\n' { newline(); } | ~('\'' | '\n'))* '\'' ;
COMMENT
    : "--[[" (options { greedy = false; } : '\n' { newline(); } | ~'\n')*
      "]]" { _ttype = Token.SKIP; }
    ;
WS : (' ' | '\t' | '\n' { newline(); })+ { _ttype = Token.SKIP; } ;
ASSIGN : ":=" ;
SEMICOLON : ';' ;
CARET : '^' ;
LPAREN : '(' ;
RPAREN : ')' ;
LBRACE : '{' ;
RBRACE : '}' ;
COMMA : ',' ;
