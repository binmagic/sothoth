package sothoth.ocean.transaction;

import meta.common.source.Source;
import meta.common.source.Sources;
import org.jgrapht.alg.cycle.CycleDetector;
import org.jgrapht.graph.DefaultEdge;
import org.jgrapht.graph.DirectedMultigraph;
import org.jgrapht.traverse.TopologicalOrderIterator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import sothoth.ocean.tablemodel.TableManager;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathExpression;
import javax.xml.xpath.XPathFactory;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class LockOrderChecker
{
    private static final Logger LOGGER = LoggerFactory.getLogger("ocean");
    public static LockOrderChecker INSTANCE = new LockOrderChecker();
    private Map<Integer, String> tableId2LockName = new HashMap<>();

    public void addLockNameAndTableId(String lockName, int tableId)
    {
        tableId2LockName.put(tableId, lockName);
    }

    private final Map<String, Integer> lockIdMap = new HashMap<String, Integer>();
    private final Map<Integer, String> lockId2LockName = new HashMap<>();
    private int autoId = 0;
    private final Lock syncIdMap = new ReentrantLock();

    final int getLockId(String lockname)
    {
        syncIdMap.lock();
        try
        {
            Integer i = lockIdMap.get(lockname);
            if (null != i)
            {
                return i;
            }
            ++autoId;
            lockIdMap.put(lockname, autoId);
            lockId2LockName.put(autoId, lockname);
            return autoId;
        }
        finally
        {
            syncIdMap.unlock();
        }
    }

    public String getLockNameById(int lockId)
    {
        return lockId2LockName.getOrDefault(lockId, "null");
    }

    public void initializeLockIdMap()
    {
        Set<String> allLockname = new HashSet<>(tableId2LockName.values());
        InputStream is = null;
        try
        {
            List<Source> sources = Sources.loadSource("ocean.locks.xml", null, null, null);
            is = sources.get(0).openStream();
        }
        catch (Exception e)
        {
            LOGGER.warn("加载ocean.locks.xml失败", e);
        }

        if (is != null)
        {
            try
            {
                Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(is);
                DirectedMultigraph<String, DefaultEdge> lockDag = new DirectedMultigraph<>(DefaultEdge.class);
                XPath xpath = XPathFactory.newInstance().newXPath();
                XPathExpression expr = xpath.compile("/locks/module");
                NodeList modules = (NodeList)expr.evaluate(doc, XPathConstants.NODESET);
                for (int m = 0; m < modules.getLength(); ++m)
                {
                    Element module = (Element)modules.item(m);
                    NodeList nlist = module.getChildNodes();
                    ArrayList<String> locks = new ArrayList<String>(nlist.getLength());
                    for (int i = 0; i < nlist.getLength(); ++i)
                    {
                        Node node = nlist.item(i);
                        if (Node.ELEMENT_NODE != node.getNodeType())
                        {
                            continue;
                        }
                        Element e = (Element)node;
                        if (!e.getNodeName().equals("lock"))
                        {
                            continue;
                        }
                        String lockname = e.getAttribute("name");
                        if (!allLockname.contains(lockname))
                        {
                            throw new RuntimeException(String.format("%s不是合法的lockname", lockname));
                        }
                        lockDag.addVertex(lockname);
                        if (!locks.isEmpty())
                        {
                            String lastlock = locks.get(locks.size() - 1);
                            lockDag.addEdge(lastlock, lockname);
                        }
                        locks.add(lockname);

                    }
                }

                // 检测锁定义是否存在环
                checkLockCycle(lockDag);

                // 生成锁顺序
                TopologicalOrderIterator<String, DefaultEdge> it = new TopologicalOrderIterator<String, DefaultEdge>(lockDag);
                while (it.hasNext())
                {
                    getLockId(it.next());
                }

                for (String lockName : tableId2LockName.values())
                {
                    if (!lockIdMap.containsKey(lockName))
                    {
                        LOGGER.warn(String.format("%s 未定义锁顺序", lockName));
                    }
                }
            }
            catch (Exception e)
            {
                throw new RuntimeException(e);
            }
            finally
            {
                try
                {
                    is.close();
                }
                catch (IOException e)
                {
                    LOGGER.warn("close ocean.locks.xml失败", e);
                }
            }
        }
        else
        {
            final String[] lockNames = allLockname.toArray(new String[allLockname.size()]);
            // 排序以后，锁的顺序就不会由于逻辑执行顺序而变。有利于...(我也说不上)。
            Arrays.sort(lockNames);
            for (String lockName : lockNames)
            {
                this.getLockId(lockName);
            }
        }

        for (Map.Entry<Integer, String> entry : tableId2LockName.entrySet())
        {
            TableManager.getInstance().getTable(entry.getKey()).setLockOrder(lockIdMap.getOrDefault(entry.getValue(), Integer.MAX_VALUE));
        }

    }

    private void checkLockCycle(final DirectedMultigraph<String, DefaultEdge> lockDag)
    {
        // 检测锁环
        CycleDetector<String, DefaultEdge> cycleDetector = new CycleDetector<>(lockDag);
        Set<String> cycle = cycleDetector.findCycles();
        if (!cycle.isEmpty())
        {
            StringBuilder sb = new StringBuilder("检测到环 : ");
            for (String lock : cycle)
            {
                sb.append(lock).append(" ");
            }
            throw new RuntimeException(sb.toString());
        }
    }
}
