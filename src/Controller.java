package us.hall.qcapp;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.InputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.net.URL;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.ResourceBundle;
import javafx.application.Platform;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.stage.FileChooser;
import javafx.stage.FileChooser.ExtensionFilter;
import javafx.stage.Stage;

public class Controller implements Initializable
{

	final static PrintStream sysout = System.out;
	private final boolean debug = true;
	
	Stage primaryStage = null;
	StringBuilder sb = new StringBuilder();

	@FXML 
	private SplitPane splitPane;
	
    @FXML
    private TextArea console;

	@FXML 
	private StackPane displayContainer;
	
	@FXML
	private BorderPane displayPane;
	
	@FXML 
	private ImageView imageView;
	
	@FXML
	private TextField displayName;
	
	@FXML
	private TextField className;

	@FXML
	private CheckBox renderOpt;
	
	@FXML
	private CheckBox xmlOpt;

	@FXML 
	private TextField xmlFileName;

	HashMap<String, String> meta = new HashMap<String, String>();
	
    public void appendText(String valueOf) {
    	sb.append(valueOf);
    	if (valueOf.endsWith("\n") || valueOf.endsWith("\r\n")) {
    		String s = sb.toString();
    		if (!s.contains("WARNING:") && 
    			!s.contains("CssStyleHelper calculateValue")) {
    			if (debug) {
    				sysout.print(s);
    			}
        		Platform.runLater(() -> console.appendText(s));
        	}
        	sb.setLength(0);
        }
    }
	
	protected StackPane getDisplayContainer() {
		return displayContainer;
	}
	
	protected SplitPane getSplitPane() {
		return splitPane;
	}
	
	protected BorderPane getDisplayPane() {
		return displayPane;
	}
	
	protected HashMap<String, String> getMeta() {
		meta.put("render",Boolean.toString(renderOpt.isSelected()));
		return meta;
	}
	
	private ObservableList<Node> emptyPane = null;
	
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        OutputStream out = new OutputStream() {
            @Override
            public void write(int b) throws IOException {
                appendText(String.valueOf((char)b));
            }
        };
        System.setOut(new PrintStream(out, true));
        System.setErr(new PrintStream(out, true));
        console.setEditable(false);
        //renderOpt.setSelected(false);
        new Runnable() {
            @Override
            public void run() {
                System.err.println("JavaFX Platform initialized");
            }
        };
        final ImageView view = imageView;
        Platform.runLater(new Runnable() {
        	@Override
        	public void run() {
				try {
					ClassLoader cl = getClass().getClassLoader();
					InputStream is = cl.getResourceAsStream("strangelogo.png");
					BufferedInputStream bis = new BufferedInputStream(is);
					Image img = new Image(bis);
					view.setImage(img);
					bis.close();
					//emptyPane = renderPane.getChildren();
				}
				catch (IOException ioex) { ioex.printStackTrace(); }
			}});
    }
    
    public void initializeControls() {
    	displayName.setPromptText("Quantum Circuit");
    	className.setPromptText("org.qcapp.Main");
    	displayPane.requestFocus();
    }
    
    void setPrimaryStage(Stage primaryStage) {
    	this.primaryStage = primaryStage;
    }

	Path getXMLSave(String name) {
		FileChooser fileChooser = new FileChooser();
		StringBuilder title = new StringBuilder("Exchange XML for ").append(name);
		fileChooser.setTitle(title.toString());
		fileChooser.getExtensionFilters().addAll(new ExtensionFilter("QIS-XML", "*.xml"));
		fileChooser.setInitialFileName(name+".xml");
		File file = fileChooser.showSaveDialog(primaryStage);
		if (file != null) return file.toPath();
		return null;
	}
	
	void setTitle(String title) {
		primaryStage.setTitle(title);
	}
	
	String getTitle() {
		return primaryStage.getTitle();
	}
	
	public void setDisplayName(String name) {
    	displayName.setText(name);
    }
    
    public void setClassName(String name) {
    	className.setText(name);
    }
    
    public void setFileName(String name) {
    	xmlFileName.setText(name);
    }
    
    public boolean isXmlOpt() {
    	return xmlOpt.isSelected();
    }
    
    public boolean renderOn() {
    	return renderOpt.isSelected();
    }
}