package com.example.hive.udf;

import org.apache.hadoop.hive.ql.exec.UDFArgumentException;
import org.apache.hadoop.hive.ql.exec.UDFArgumentLengthException;
import org.apache.hadoop.hive.ql.metadata.HiveException;
import org.apache.hadoop.hive.ql.udf.generic.GenericUDF;
import org.apache.hadoop.hive.serde2.objectinspector.MapObjectInspector;
import org.apache.hadoop.hive.serde2.objectinspector.ObjectInspector;
import org.apache.hadoop.hive.serde2.objectinspector.primitive.PrimitiveObjectInspectorFactory;
import org.apache.hadoop.hive.serde2.objectinspector.primitive.StringObjectInspector;

import java.util.Map;

public class ReplaceVarsUDF extends GenericUDF {

    private StringObjectInspector tableNameOI;
    private MapObjectInspector mapOI;
    private StringObjectInspector mapKeyOI;
    private StringObjectInspector mapValueOI;

    @Override
    public ObjectInspector initialize(ObjectInspector[] arguments) throws UDFArgumentException {
        // 参数个数检查
        if (arguments.length != 2) {
            throw new UDFArgumentLengthException("replace_vars 需要 2 个参数");
        }
        // 第一个参数必须是 STRING 类型
        if (!(arguments[0] instanceof StringObjectInspector)) {
            throw new UDFArgumentException("第一个参数必须是 STRING 类型");
        }
        // 第二个参数必须是 MAP 类型
        if (!(arguments[1] instanceof MapObjectInspector)) {
            throw new UDFArgumentException("第二个参数必须是 MAP 类型");
        }

        tableNameOI = (StringObjectInspector) arguments[0];
        mapOI = (MapObjectInspector) arguments[1];

        // 检查 Map 的 key 和 value 必须是 STRING 类型
        ObjectInspector keyOI = mapOI.getMapKeyObjectInspector();
        ObjectInspector valueOI = mapOI.getMapValueObjectInspector();
        if (!(keyOI instanceof StringObjectInspector) || !(valueOI instanceof StringObjectInspector)) {
            throw new UDFArgumentException("Map 的 key 和 value 都必须是 STRING 类型");
        }
        mapKeyOI = (StringObjectInspector) keyOI;
        mapValueOI = (StringObjectInspector) valueOI;

        // 返回类型为 STRING
        return PrimitiveObjectInspectorFactory.javaStringObjectInspector;
    }

    @Override
    public Object evaluate(DeferredObject[] arguments) throws HiveException {
        // 获取原始表名（使用 ObjectInspector 正确提取）
        String tableName = tableNameOI.getPrimitiveJavaObject(arguments[0].get());
        if (tableName == null) {
            return null;
        }

        // 获取 Map
        Map<?, ?> varMap = mapOI.getMap(arguments[1].get());
        if (varMap == null || varMap.isEmpty()) {
            return tableName;
        }

        // 遍历 Map，替换占位符
        String result = tableName;
        for (Map.Entry<?, ?> entry : varMap.entrySet()) {
            String key = mapKeyOI.getPrimitiveJavaObject(entry.getKey());
            String value = mapValueOI.getPrimitiveJavaObject(entry.getValue());
            if (key != null && value != null) {
                String placeholder = "${" + key + "}";
                result = result.replace(placeholder, value);
            }
        }
        return result;
    }

    @Override
    public String getDisplayString(String[] children) {
        StringBuilder sb = new StringBuilder("replace_vars(");
        for (int i = 0; i < children.length; i++) {
            if (i > 0) sb.append(", ");
            sb.append(children[i]);
        }
        sb.append(")");
        return sb.toString();
    }
}