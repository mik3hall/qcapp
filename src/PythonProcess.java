package us.hall.qcapp;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermission;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import javafx.stage.FileChooser;
import org.antlr.stringtemplate.StringTemplate;
import org.antlr.stringtemplate.StringTemplateGroup;
import org.antlr.stringtemplate.language.DefaultTemplateLexer;

public class PythonProcess {

	private static final boolean isWin = System.getProperty("os.name").startsWith("Win");
	private PyOutWaiter waiter = null;
	String fileName = null;
	Controller controller = null;
	boolean xmlOpt = false;
	PythonAPI api = PythonAPI.QisKit;
	
	public enum PythonAPI {
		QisKit,
		Cirq
	}
	
	private static PythonProcess pythonProcess = null;
	private PrintStream procout;
	private	PrintStream out = System.out;
	private Path qisVenv = null, 
				 cirqVenv = null,
				 qisWrapper = null,
				 cirqWrapper = null;
	StringTemplateGroup stg = null;
	
	public PythonProcess() {
		//p = init();
	}
	
	public void processScript() {
		if (api == PythonAPI.QisKit) {
			qiskitRun(fileName, controller, xmlOpt);
		}
		else {
		}
	}
	
	public void open(String fileName, Controller controller) {
		/*
		if (pythonProcess == null) {
			pythonProcess = new PythonProcess();
		}
		*/
		this.fileName = fileName;
		this.controller = controller;
		
		xmlOpt = controller.isXmlOpt();
		//System.out.println("xml opt is " + xmlOpt);
		PythonAPI api = findAPI(fileName);
		try {
			if (api == PythonAPI.QisKit) {
				if (qisVenv == null) {
					init(PythonAPI.QisKit);
				}
				else {
					System.out.println("Invoking Qiskit");
					qiskitRun(fileName, controller, xmlOpt);
				}
			}
			else {
				System.out.println("Invoking Cirq");
				cirqRun(fileName, controller, xmlOpt);
			}
		}
		catch (Exception ex) {
			ex.printStackTrace();
		}
		//qiskit.read("print('Hello, World!')");
		//StringBuilder cmd = new StringBuilder("exec(open(\"");
		//cmd.append(selectedFile.toString());
		//cmd.append("\").read(), globals())");
		//qiskit.read(cmd.toString());
		//return;
	}
	
	public void pythonRun(String script) {
		System.out.println(script);
	}
	
	public void qiskitRun(String scriptPath, Controller controller, boolean xmlOpt) {
		Path qiskitScript = null;
		String[] execArgs = null;
		int lastSeparatorIdx = scriptPath.lastIndexOf(File.separator)+1;
		int extensionIdx = scriptPath.indexOf(".py");
		String name = scriptPath.substring(lastSeparatorIdx, extensionIdx);
		System.out.println("Name " + name);
		boolean isWin = System.getProperty("os.name").startsWith("Win");
		StringTemplate executeT = stg.getInstanceOf("execute");
		executeT.setAttribute("venvPath", qisVenv.toString());
		executeT.setAttribute("wrapperPath", qisWrapper.toString());
		executeT.setAttribute("scriptPath", scriptPath);
		executeT.setAttribute("isWin", isWin);
		try {
			if (isWin) {
				qiskitScript = Files.createTempFile("qiskit_script", ".bat");
				execArgs = new String[] { "cmd", "/c", qiskitScript.toString() };
			}
			else {
				qiskitScript = Files.createTempFile("qiskit_script", ".sh");
				Set<PosixFilePermission> permissions = Files.getPosixFilePermissions(qiskitScript);
				permissions.add(PosixFilePermission.OWNER_EXECUTE);
				Files.setPosixFilePermissions(qiskitScript, permissions);	
				execArgs = new String[] { qiskitScript.toString() };			
			}
			System.out.println("qiskitScript " + qiskitScript.toString());
			FileWriter fileWriter = new FileWriter(qiskitScript.toString(), true);   
			BufferedWriter bw = new BufferedWriter(fileWriter);
			Path xml = null;
			if (xmlOpt) {
				xml = controller.getXMLSave(name);
				if (xml == null) {
					System.out.println("Save XML not selected.");
				}
			}
			if (xml == null) {
				xml = Files.createTempFile("xmlout",".xml");
			}
			executeT.setAttribute("xmlfile", xml.toString());
			System.out.println(executeT);
			bw.write(executeT.toString());
			bw.close();
			String result = rtexec(execArgs, true, this);
			new StrangeProgram(xml.toFile());
			//System.out.println(result);
		}
		catch (IOException ioex) { ioex.printStackTrace(); }
	}
	
	public void cirqRun(String scriptPath, Controller controller, boolean xmlOpt) {
		Path cirqScript = null;
		String[] execArgs = null;
		
		if (cirqVenv == null) {
			init(PythonAPI.Cirq);
		}
		boolean isWin = System.getProperty("os.name").startsWith("Win");
		System.out.println(scriptPath);
		StringTemplate executeT = stg.getInstanceOf("execute");
		executeT.setAttribute("venvPath", cirqVenv.toString());
		executeT.setAttribute("wrapperPath", cirqWrapper.toString());
		executeT.setAttribute("scriptPath", scriptPath);
		executeT.setAttribute("isWin", isWin);
		try {
			if (isWin) {
				cirqScript = Files.createTempFile("cirq_script", ".bat");
				execArgs = new String[] { "cmd", "/c", cirqScript.toString() };
			}
			else {
				cirqScript = Files.createTempFile("cirq_script", ".sh");
				Set<PosixFilePermission> permissions = Files.getPosixFilePermissions(cirqScript);
				permissions.add(PosixFilePermission.OWNER_EXECUTE);
				Files.setPosixFilePermissions(cirqScript, permissions);	
				execArgs = new String[] { cirqScript.toString() };	
			}
			System.out.println("cirqScript " + cirqScript.toString());
			FileWriter fileWriter = new FileWriter(cirqScript.toString(), true);   
			BufferedWriter bw = new BufferedWriter(fileWriter);
			Path xml = Files.createTempFile("xmlout",".xml");
			executeT.setAttribute("xmlfile", xml.toString());
			System.out.println(executeT);
			bw.write(executeT.toString());
			bw.close();
			String result = rtexec(execArgs, true, this);
			System.out.println(xml + " " + Files.size(xml));
			new StrangeProgram(xml.toFile());
			//System.out.println(result);
		}
		catch (IOException ioex) { ioex.printStackTrace(); }
		
	}

	private  Optional<String> findAPIImport(String filePath) {
        try (Stream<String>lines = Files.lines(Paths.get(filePath))) {
            	return lines.filter(line -> (line.contains("qiskit") || line.contains("cirq")) && line.contains("import"))
                .findFirst(); // Stops after finding the first match
        } catch (IOException e) {
            System.err.println("Error reading file: " + e.getMessage());
            return Optional.empty(); 
        }
    }
    
    private PythonAPI findAPI(String filePath) {
    	Optional<String> api = findAPIImport(filePath);
        if (api.isPresent()) {
        	if (api.get().contains("qiskit")) return PythonAPI.QisKit;
        	return PythonAPI.Cirq;
    	}
    	return null;
    }
	
	private String rtexec(String[] args, boolean echo, PythonProcess pythonProcess) {
       try {
       	   for (String arg : args) {
       	   	System.out.println(arg);
       	   }
           StringBuffer execout = new StringBuffer();
           ProcessBuilder pb = new ProcessBuilder(args);
           if (isWin) {
           	   // Fetch the existing environment and inject system variables
           	   System.out.println("adding system PATH...");
           	   System.out.println(System.getenv("PATH"));
			   Map<String, String> env = pb.environment();
			   env.put("PATH", System.getenv("PATH")); 
           }
           Process proc = pb.start();
           waiter = new PyOutWaiter(proc, System.out, pythonProcess);
           proc.waitFor(); 
           return execout.toString();
       }
       catch(Throwable tossed) { tossed.printStackTrace(); }
       return "-";
    }
   	
	private final void init(PythonAPI pyAPI) {
		InputStream is = null;
		ProcessBuilder pb; 
		StringTemplate launchT = null;
		Path init_script = null;
		Path wrapperPath = null;
		boolean isWin = System.getProperty("os.name").startsWith("Win");
		try {
			is = getClass().getResourceAsStream("python.stg");
			stg = new StringTemplateGroup(new InputStreamReader(is),DefaultTemplateLexer.class);	
			if (pyAPI.name().equals("QisKit")) {
				qisVenv = Files.createTempDirectory("qiskit_env");
				launchT = stg.getInstanceOf("launchQiskit");
				launchT.setAttribute("path", qisVenv.toString());
				if (isWin) {
					launchT.setAttribute("isWin", true);
				}
				is = getClass().getResourceAsStream("qiskit_wrapper.py");
				if (is == null) {
					// Handle case where resource is not found
					System.err.println("Resource not found: qiskit_wrapper.py");
					return;
				}
				wrapperPath = Files.createTempFile("qiskit_wrapper", ".py");
				qisWrapper = wrapperPath;
			}
			else {
				cirqVenv = Files.createTempDirectory("cirq_env");
				launchT = stg.getInstanceOf("launchCirq");
				launchT.setAttribute("path", cirqVenv.toString());
				is = getClass().getResourceAsStream("cirq_wrapper.py");
				if (is == null) {
					// Handle case where resource is not found
					System.err.println("Resource not found: cirq_wrapper.py");
					return;
				}
				wrapperPath = Files.createTempFile("cirq_wrapper", ".py");
				cirqWrapper = wrapperPath;
			}
			Path initScript = null;
			String[] execArgs = null;
			if (isWin) {
				//StringBuilder venv = new StringBuilder("python.exe -m venv ");
				//venv.append(qisVenv.toString());
				/*
			    execArgs = new String[] { "python.exe", "-m", "venv", qisVenv.toString() };
			    String result = rtexec(execArgs, true);
			    StringBuilder act = new StringBuilder(qisVenv.toString());
			    act.append("\\Scripts\\activate.bat");
			    execArgs = new String[] { act.toString() }; 
			    result = rtexec(execArgs, true);
				execArgs = new String[] { qisVenv.toString()+"/Scripts/python.exe", "-m", "pip", "install", "qiskit", "qiskit-ibm-runtime", "qiskit-aer", "matplotlib", "pylatexenc" };
				//result = rtexec(execArgs, true);
				*/
				initScript = Files.createTempFile("init_script", ".bat");
				execArgs = new String[] { "cmd", "/c", initScript.toString() };
				//execArgs = new String[] { "cmd", "/c", "c:\\Users\\vboxuser\\Documents\\qcapp\\init_script.bat"};
			}
			else {
				initScript = Files.createTempFile("init_script", ".sh");
				Set<PosixFilePermission> permissions = Files.getPosixFilePermissions(initScript);
            	permissions.add(PosixFilePermission.OWNER_EXECUTE);
            	Files.setPosixFilePermissions(initScript, permissions);
            	execArgs = new String[] { initScript.toString() };
			}
			FileWriter fileWriter = new FileWriter(initScript.toString(), true);   
    		BufferedWriter bw = new BufferedWriter(fileWriter);
    		System.out.println(launchT);
    		bw.write(launchT.toString()); 
    		bw.close();
    		//String result = rtexec(execArgs, true);  
    		final String[] initArgs = execArgs;
    		Thread initThread = new Thread(() -> {
    			rtexec(initArgs, true, this);
    		});
    		initThread.setName(pyAPI.toString());
    		initThread.setDaemon(true);
    		initThread.start(); 
			long wrote = Files.copy(is, wrapperPath , StandardCopyOption.REPLACE_EXISTING);
			is.close();
			return;
    		//System.out.println(result);
			//return pb.start();
		}
		catch (Exception ex) {
			ex.printStackTrace();
			if (is != null) {
				try {
					is.close();
				}
				catch (IOException ioex) {
					ioex.printStackTrace();
				}
			}
			else {
				ex.printStackTrace();
			}
		}
		throw new IllegalStateException("Failed to initialize QISKit python environment");
	}	
}

class PyOutWaiter {
	int incomplete = 2;
	
	PyOutWaiter(Process proc, PrintStream out, PythonProcess pythonProcess) {
		String api = Thread.currentThread().getName();
		new PyOutThread(this,proc.getInputStream(), 
						"PyOutThread " + api, out, 
						pythonProcess).start();
		new PyOutThread(this,proc.getErrorStream(), 
						"PyErrThread " + api, out, 
						pythonProcess).start();
	}

	synchronized void postComplete() {
		incomplete--;
		if (incomplete == 0) notifyAll();
	} 
	
	public synchronized void rtwait() throws InterruptedException {
		if (incomplete > 0) super.wait(); 
	}
}

class PyOutThread extends Thread {
	PyOutWaiter waiter;
	InputStream is;
	PrintStream out;
	PythonProcess pythonProcess;
	
	PyOutThread(PyOutWaiter waiter, InputStream is, String name, 
					PrintStream out, PythonProcess pythonProcess) {
		this.waiter = waiter;
		this.is = is;
		this.out = out;
		this.pythonProcess = pythonProcess;
		setName(name);
	}

	public void run() {
		try (BufferedReader reader = new BufferedReader(
			new InputStreamReader(is))) {				
		String line;
		while ((line = reader.readLine()) != null) {
			// updateMessage safely queues the string for the JavaFX UI thread
			System.out.println(line);
			if (line.endsWith("Initialization Complete") || 
					line.endsWith("Initialization Complete\"")) {
				if (Thread.currentThread().getName().endsWith("QisKit")) {
					pythonProcess.processScript();
				}
			}
		}
		} catch (IOException ioex) {
			System.out.println("Error executing process: " + ioex.getMessage());
		}
		/*
		byte[] buffer = new byte[256];
		try {
			int outlen = is.read(buffer, 0, buffer.length);
			while (outlen > -1) {
				out.write(buffer,0,outlen);
				outlen = is.read(buffer, 0, buffer.length);
			}
		}
		catch (IOException ioex) { ioex.printStackTrace(); }	
		*/
		waiter.postComplete();
	}
}

