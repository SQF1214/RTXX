package com.goodyear.xiot.system.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.base.utils.BeanCopyUtil;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import com.goodyear.xiot.system.api.model.vo.XiotSystemMenuVo;
import com.goodyear.xiot.system.srv.entity.XiotSystemMenu;
import com.goodyear.xiot.system.srv.mapper.system.XiotSystemMenuMapper;
import com.goodyear.xiot.system.srv.service.XiotSystemMenuService;
import lombok.Data;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * <p>
 * 菜单管理 服务实现类
 * </p>
 *
 * @author SPF
 * @since 2021-12-02
 */
@Service
public class XiotSystemMenuServiceImpl extends ServiceImpl<XiotSystemMenuMapper, XiotSystemMenu> implements XiotSystemMenuService {

    @Resource
    private XiotSystemMenuMapper menuMapper;


    private void parentExists(Long parentId) {
        if (parentId==0){
            return;
        }
        XiotSystemMenu menu=this.getOne(new QueryWrapper<XiotSystemMenu>().lambda().eq(XiotSystemMenu::getMenuId,parentId));
        if (menu==null){
            throw new BusinessException(SystemErrorCodeEnum.SYSTEM_MENU_PARENTNOTEXISTS);
        }
    }

    @Override
    public List<XiotSystemMenu> getList() {
        return this.list(new QueryWrapper<XiotSystemMenu>().lambda().eq(XiotSystemMenu::getIsRequired, true).ne ( XiotSystemMenu::getName,"租户管理" ));
    }

    @Override
    public List<XiotSystemMenuVo> getListByParentId(Long parentId) {
        List<XiotSystemMenu> subList=this.list(new QueryWrapper<XiotSystemMenu>().lambda().eq(XiotSystemMenu::getParentId,parentId));
        List<XiotSystemMenuVo> voList= BeanCopyUtil.copyListProperties(subList,XiotSystemMenuVo::new);
        return voList;
    }

    @Override
    public Set<String> getPermsByUserId(Long userId) {
        return menuMapper.getPermsByUserId(userId);
    }

    @Override
    public XiotSystemMenuVo addMenu(XiotSystemMenu menu) {
        return null;
    }

    @Override
    public int updateMenu(XiotSystemMenu menu) {
        this.parentExists(menu.getParentId());
        this.menuDuplicate(menu);
        this.updateById(menu);
        return 1;
    }



    private void makeTreeToThreeLevel(XiotadminMenuTreeNode treeNode, XiotadminMenuTreeNode secondNode){
        if (treeNode.getData()!=null){ // NOSONAR
//            log.debug("处理树节点:"+treeNode.getData().getMenuId()+",name:"+treeNode.getData().getName()+"level:"+treeNode.level);
        }else {
//            log.debug("开始吧树变成3层");
        }

        for (XiotadminMenuTreeNode subNode:treeNode.subNodes){
            /*
             *如果是大于等于第三层的话。就处理节点
             * 为什么可以直接用treeNode的menuId因为按照tree的特性肯定是第三层的先被处理到
             * 再去递归处理3的子节点。就是level=4，5，6.。。之类的。那个时候传进去的treeNode的parentId是已经被修正成第二层的那个
             *
             */
            if(subNode.level==3){
                subNode.getData().setParentId(treeNode.getData().getMenuId());//这个时候的treeNode应该是第二层的取menuId
                makeTreeToThreeLevel(subNode,treeNode);//这个时候treeNode是第二层节点，把所有4，5层的节点都弄到第三层来，减少树深度
                subNode.setSubNodes(new ArrayList<>());//清空第三层的字节点信息
            }
            if (subNode.level>3) {
                if (secondNode==null){
                    //应该是bug
                    log.error("树变3层发生BUG1！！，结构错误");
                }else{
                    subNode.getData().setParentId(secondNode.getData().getMenuId());
                }

            }
            //递归一下
            makeTreeToThreeLevel(subNode,secondNode);
        }
        //是在递归处理的话。清除树
        if (secondNode!=null){
            //把4-N层的节点加到第2层节点的临时数据下
            secondNode.tmpNodes.addAll(treeNode.getSubNodes());
            treeNode.setSubNodes(new ArrayList<>());
        }
    }

    private List<XiotSystemMenu> fillTree(XiotadminMenuTreeNode treeNode, List<XiotSystemMenu> menuList, Long parentId){
        List<XiotSystemMenu> removeList=new ArrayList<>();
        for (XiotSystemMenu menu:menuList){
            if (menu.getParentId().equals(parentId)){
                treeNode.addSubNodeWithData(menu);


                removeList.add(menu);
            }
        }
        return removeList;
    }

    private void diguiFillTree(List<XiotadminMenuTreeNode> treeNodeList, List<XiotSystemMenu> menuList){
        //遍历节点
        for (XiotadminMenuTreeNode treeNode:treeNodeList){
            //填充该节点的子节点
            List<XiotSystemMenu> removeList=fillTree(treeNode,menuList,treeNode.getData().getMenuId());
            menuList.removeAll(removeList);
            //如果该节点有子节点。那么就把该节点的子节点也去填充掉
            if (treeNode.getSubNodes().size()>0){
                diguiFillTree(treeNode.getSubNodes(),menuList);
            }
        }

    }

    @Data
    abstract class TreeNode<T,S extends TreeNode> extends Object{
        T data;
        List<S> subNodes;
        //         List<T> subDataArr;//有点多余。subNode就能干了
        S parentNode;
        List<S> tmpNodes;
        int level;
        List<T>getAllData(){
            List<T> list=new ArrayList<>();
            if (data!=null){
//                log.info("添加:"+data);
                list.add(data);
            }
//            list.addAll(this.subDataArr);

            if (subNodes.size()>0){
                for (S subNode:subNodes){
                    list.addAll(subNode.getAllData());
                }
            }
            if (tmpNodes.size()>0){
                for (S subNode:tmpNodes){
                    list.addAll(subNode.getAllData());
                }
            }
            return list;

        }
        public abstract void addSubNodeWithData(T data);
    }

    public List<XiotSystemMenuVo> getThreeLevelMenuListV2(List<Long> menuIds) {
        if (menuIds==null || menuIds.size()==0){
            return new ArrayList<>();
        }
        QueryWrapper<XiotSystemMenu> queryWrapper=new QueryWrapper<>();
        //筛选掉按钮的菜单
        queryWrapper.lambda().in(XiotSystemMenu::getMenuId,menuIds).ne(XiotSystemMenu::getType,2);
        //查出所有的menu
        XiotadminMenuTreeNode tree=new XiotadminMenuTreeNode();

        List<XiotSystemMenu> menuList=this.list(queryWrapper);

        //find root
        List<XiotSystemMenu> removeList= this.fillTree(tree,menuList,0L);
        menuList.removeAll(removeList);
        this.diguiFillTree(tree.getSubNodes(),menuList);
        this.makeTreeToThreeLevel(tree,null);


        //动作链管理需要特殊处理
        for (XiotadminMenuTreeNode rootNode:tree.getSubNodes()){
            if (rootNode.getData().getName().equals("自动联动")){
                for (XiotadminMenuTreeNode secondNode:rootNode.getSubNodes()){
                    if (secondNode.getData().getName().equals("动作链管理")){
                        for (XiotadminMenuTreeNode thirdNode:secondNode.getSubNodes()){
                            thirdNode.getData().setParentId(secondNode.getData().getParentId());

                        }
                    }
                }

            }
        }
        List<XiotSystemMenu> threeLevelMenu=tree.getAllData();
        List<XiotSystemMenuVo> result=BeanCopyUtil.copyListProperties(threeLevelMenu,XiotSystemMenuVo::new);
        return result;
    }

    private void menuDuplicate(XiotSystemMenu menu) {
        XiotSystemMenu result=this.getById(menu.getMenuId());
        if (result==null){
            throw new BusinessException(SystemErrorCodeEnum.SYS_PARAM_ERROR);
        }
        String perms= result.getPerms();
        int size=this.list(new QueryWrapper<XiotSystemMenu>().lambda().eq(XiotSystemMenu::getPerms,perms)).size();
        if (size>1){
            throw new BusinessException(SystemErrorCodeEnum.SYSTEM_MENU_DUPLICATENAME);
        }
    }

    class XiotadminMenuTreeNode extends TreeNode<XiotSystemMenu,XiotadminMenuTreeNode>{
        XiotadminMenuTreeNode(){
            subNodes=new ArrayList<>();
            tmpNodes=new ArrayList<>();
        }
        public boolean equals(XiotadminMenuTreeNode o) { // NOSONAR
            return o.data.getMenuId() == this.data.getMenuId();// NOSONAR
        }

        @Override
        public int hashCode() { // NOSONAR
            return this.data.getMenuId().hashCode();
        }


        @Override
        public void addSubNodeWithData(XiotSystemMenu data) {
            XiotadminMenuTreeNode node=new XiotadminMenuTreeNode();

            node.data=data;
            node.parentNode=this;
            node.level=this.level+1;
            this.subNodes.add(node);
            //按照orderNum升序
            this.subNodes.sort(new Comparator<XiotadminMenuTreeNode>() {
                @Override
                public int compare(XiotadminMenuTreeNode o1, XiotadminMenuTreeNode o2) {
                    if(o1.getData().getOrderNum()>o2.getData().getOrderNum()){
                        return 1;
                    }else{
                        return -1;
                    }
                }
            });
//            this.subDataArr.add(data);
        }
    }
}
