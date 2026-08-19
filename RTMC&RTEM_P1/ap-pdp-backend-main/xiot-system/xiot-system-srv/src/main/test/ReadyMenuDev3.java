import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;

import com.goodyear.xiot.system.srv.XiotSystemApplication;
import com.goodyear.xiot.system.srv.entity.XiotSystemMenu;
import com.goodyear.xiot.system.srv.entity.XiotSystemRoleMenu;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.system.srv.mapper.system.XiotSystemMenuMapper;
import com.goodyear.xiot.system.srv.mapper.system.XiotSystemRoleMenuMapper;
import lombok.Data;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import javax.annotation.Resource;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.net.URLDecoder;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @program: xiot_platform
 * @description:
 * @author: hcy
 * @create: 2021-01-25 15:59
 */
@ActiveProfiles("pre")
@Slf4j
@SpringBootTest(classes = XiotSystemApplication.class)
public class ReadyMenuDev3 {
    @Resource
    XiotSystemMenuMapper menuMapper;
    @Resource
    XiotSystemRoleMenuMapper roleMenuMapper;

    @Data
    class MenuNode extends Object{
        private String name;
        private String ext;
        private List<MenuNode> subNodeList;
        private int level;

        public String metaTitle(){
            JSONObject jsonObject= (JSONObject) JSON.parse(ext);
            JSONObject metaObject= (JSONObject)jsonObject.get("meta");
            return (String) metaObject.get("title");
        }
        @Override
        public String toString() {
            String str="name='" + name + '\'' +
                    ", ext='" + ext + '\''+"\n";
            int tmp=level;
            while (tmp-1>0){
                str="  "+str;
                tmp-=1;
            }
            if (subNodeList!=null) {
                for (MenuNode subNode : subNodeList) {
                    str += subNode.toString();
                }
            }


            return str;
        }
    }
    @Test
    public void getRoleMuen(){
        BizContext.setTenantId ( Long.valueOf ( 2 ) );

        Set<Long> roleIdSet = new LinkedHashSet <> (  );
        roleIdSet.add ( ( long ) 1 );
        roleIdSet.add ( ( long ) 2 );
        List<Long> menuIdList = new ArrayList <> (  );
        for ( Long i = Long.valueOf ( 3 ) ; i <= 61  ; i++ ) {
            menuIdList.add ( i );
        }
        for (Long roleId:roleIdSet){
            for (Long menuId:menuIdList){
                XiotSystemRoleMenu roleMenu=new XiotSystemRoleMenu();
                roleMenu.setRoleId(roleId);
                roleMenu.setMenuId(menuId);
                roleMenuMapper.insert(roleMenu);
            }
        }

    }
    @Test
    public void coverMenu(){
        BizContext.setTenantId ( Long.valueOf ( 2 ) );
        try {
            String menuText=getMenuFileContent();
            JSONArray jsonArray= (JSONArray) JSONArray.parse(menuText);
            List<MenuNode> menuList=new ArrayList<>();
            //遍历跟节点
            for (Object object:jsonArray){
                JSONObject jsonObject=(JSONObject)object;
                MenuNode menuNode=new MenuNode();
                menuNode.level=1;
                menuNode.setName((String) jsonObject.get("name"));
                JSONArray children=(JSONArray) jsonObject.get("children");
                if (children!=null){
                    menuNode.subNodeList=new ArrayList<>();
                    fillMenu(menuNode,children,menuNode.level+1);
                }
                jsonObject.remove("children");


                String extInfo=extInfoForMap(jsonObject);
                menuNode.setExt(extInfo);
                menuList.add(menuNode);
            }

        Map<String,String> menuNameMap=new HashMap<>();
//            menuNameMap.put("map","首页");
//            menuNameMap.put("deviceAccess","设备接入");
//            menuNameMap.put("deviceManage","设备管理");
//            menuNameMap.put("alarm","告警管理");
//            menuNameMap.put("notice","通知管理");
//            menuNameMap.put("linkage","场景联动");
//            menuNameMap.put("configuration","物联组态");
//            menuNameMap.put("analysis","数据分析");
//            menuNameMap.put("subscribe","数据订阅");
//            menuNameMap.put("system","系统配置");

            menuNameMap.put("map","感知设备展示");
            menuNameMap.put("deviceManage","感知设备管理");
            menuNameMap.put("remoteControl","智能远控");
            menuNameMap.put("dataManage","数据管理");
            menuNameMap.put("vehicleLocalization","车辆定位");
            menuNameMap.put("subscribe","统一服务");
            menuNameMap.put("analysis","运维统计");
            menuNameMap.put("alarm","告警管理");
            menuNameMap.put("deviceAccess","数据集成");
            menuNameMap.put("system","系统配置");
            menuMapper.clean();
            Long  orderNum=0L;
            for (MenuNode menuNode:menuList){
                System.out.println(menuNode);
                System.out.println("----------------------");
                XiotSystemMenu menu=new XiotSystemMenu();
                menu.setName(menuNameMap.get(menuNode.getName()));
                menu.setParentId(0L);
                menu.setExt(menuNode.getExt());
                menu.setOrderNum(orderNum++);
                menuMapper.insert(menu);
                insertSub(menu.getMenuId(),menuNode.subNodeList,0L);
            }
            //角色处理
         //   coverRoleMenu();
        } catch (Exception e) {
            log.error(e.toString());
            
        }


    }
    @Test
    public void coverRoleMenu() {
        BizContext.setTenantId ( Long.valueOf ( 2 ) );
        List<XiotSystemRoleMenu> roleMenuList=roleMenuMapper.selectList(null);
        Set<Long> roleIdSet=roleMenuList.stream().map(roleMenu->roleMenu.getRoleId()).collect(Collectors.toSet());

        List<XiotSystemMenu> menuList=menuMapper.selectList(null);
        List<Long> menuIdList=menuList.stream().map(menu->menu.getMenuId()).collect(Collectors.toList());
        for (Long roleId:roleIdSet){
            for (Long menuId:menuIdList){
                XiotSystemRoleMenu roleMenu=new XiotSystemRoleMenu();
                roleMenu.setRoleId(roleId);
                roleMenu.setMenuId(menuId);
                log.info( "roleMenu = " + roleMenu );
                roleMenuMapper.insert(roleMenu);
            }
        }


    }

    private void insertSub(Long menuId, List<MenuNode> subNodeList, Long orderNum) {
        if (subNodeList==null)return;
        for (MenuNode menuNode:subNodeList){
            System.out.println(menuNode);
            System.out.println("----------------------");
            XiotSystemMenu menu=new XiotSystemMenu();
            menu.setName(menuNode.metaTitle());
            menu.setParentId(menuId);
            menu.setExt(menuNode.getExt());
            menu.setOrderNum(orderNum++);
            menuMapper.insert(menu);
            insertSub(menu.getMenuId(),menuNode.subNodeList,0L);
        }

    }

    public String extInfoForMap(Map<String,Object> objectMap){
        String extInfo= JSON.toJSONString(objectMap, SerializerFeature.UseSingleQuotes);
        extInfo=extInfo.replaceAll("\'(\\w+)\'(\\s*:\\s*)", "$1$2");//去掉key的引号
        return extInfo;
    }


    private void fillMenu(MenuNode parentNode, JSONArray jsonArray, int level){
        //遍历跟节点
        for (Object object:jsonArray){
            JSONObject jsonObject=(JSONObject)object;
            MenuNode menuNode=new MenuNode();
            menuNode.level=level;
            menuNode.setName((String) jsonObject.get("name"));
            JSONArray children=(JSONArray) jsonObject.get("children");
            if (children!=null){
                menuNode.subNodeList=new ArrayList<>();
                fillMenu(menuNode,children, menuNode.level + 1);
            }
            jsonObject.remove("children");
            jsonObject.put("component", jsonObject.get("name"));
            String extInfo=extInfoForMap(jsonObject);
            menuNode.setExt(extInfo);
            parentNode.subNodeList.add(menuNode);
        }
    }



    String getMenuFileContent() throws Exception{
        String filepath = this.getClass().getResource("/zhongshan.txt").getPath();
        filepath= URLDecoder.decode(filepath,"utf-8");
        File file=new File(filepath);
       // Assert.assertTrue("文件不存在，无法构造menu", file.exists());
        if ( file.exists ()==true ){
            BufferedReader bufferedReader=new BufferedReader(new FileReader(file)); // NOSONAR
            StringBuilder stringBuilder=new StringBuilder();
            String str;
            while ((str = bufferedReader.readLine()) != null) {
                str=str.trim();
                if (str.indexOf("import")>0){
                    //处理children里的component
                    str=str.replace("component:","component:\"");
                    str=str.replace("),",")\",");
                }

                stringBuilder.append(str);
                stringBuilder.append("\n");

            }
            String result=stringBuilder.toString();
            //处理外面的Layout
            result=result.replace("Layout","'Layout'");

            return result;
        }
        return "result";
    }

}
